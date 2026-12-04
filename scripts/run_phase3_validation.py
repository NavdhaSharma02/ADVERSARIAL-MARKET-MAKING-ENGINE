#!/usr/bin/env python3
"""Run only the frozen Phase III validation plan; does not search or access final seeds."""
import argparse
import hashlib
import json
import os
from pathlib import Path
import subprocess
import time

ROOT = Path(__file__).resolve().parents[1]


def sha(path):
    return hashlib.sha256(path.read_bytes()).hexdigest()


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--output", type=Path, default=ROOT / "results/phase3/validation")
    parser.add_argument("--workers", type=int, default=4)
    args = parser.parse_args()
    out = args.output.resolve()
    plan = out / "configuration.jsonl"
    manifest_path = out / "frozen-manifest.json"
    raw = out / "runs.jsonl"
    if not (plan.is_file() and manifest_path.is_file()):
        raise SystemExit("frozen validation plan is missing; prepare and commit it before execution")
    manifest = json.loads(manifest_path.read_text())
    revision = subprocess.check_output(["git", "rev-parse", "HEAD^"], cwd=ROOT, text=True).strip()
    if manifest["sourceRevision"] != revision or sha(plan) != manifest["configurationSha256"]:
        raise SystemExit("source revision or frozen plan checksum mismatch")
    if manifest.get("validationNotYetStarted") is not True or raw.exists():
        raise SystemExit("validation has already started; refusing another execution")
    if sha(ROOT / "experiments/phase3-validation-protocol.json") != manifest["protocolSha256"]:
        raise SystemExit("protocol changed after freeze")
    if sha(ROOT / "results/phase2/continuation/training/selected-candidates.json") != manifest["selectedR3ParametersSha256"]:
        raise SystemExit("selected R3 configuration changed after freeze")
    classpath = "target/classes:" + (ROOT / "target/classpath.txt").read_text().strip()
    java = str(Path(os.environ["JAVA_HOME"]) / "bin/java") if os.environ.get("JAVA_HOME") else "java"
    command = [java, "-Xmx720m", "-cp", classpath,
               "com.marketmaker.application.ExperimentCli", "PHASE3_VALIDATION",
               str(plan), str(raw), str(args.workers)]
    manifest["validationNotYetStarted"] = False
    manifest["executionStartedAtUtc"] = time.strftime("%Y-%m-%dT%H:%M:%SZ", time.gmtime())
    manifest["command"] = command
    manifest_path.write_text(json.dumps(manifest, indent=2) + "\n")
    started = time.monotonic()
    with (out / "execution.log").open("w") as log:
        result = subprocess.run(command, cwd=ROOT, stdout=log, stderr=subprocess.STDOUT, check=False)
    manifest["elapsedSeconds"] = time.monotonic() - started
    manifest["exitCode"] = result.returncode
    if raw.exists():
        manifest["rawSha256"] = sha(raw)
        manifest["rawBytes"] = raw.stat().st_size
    manifest_path.write_text(json.dumps(manifest, indent=2) + "\n")
    print(json.dumps({"exitCode": result.returncode, "elapsedSeconds": manifest["elapsedSeconds"],
                      "rawSha256": manifest.get("rawSha256"), "rawBytes": manifest.get("rawBytes")}, indent=2))
    result.check_returncode()


if __name__ == "__main__":
    main()
