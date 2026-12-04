#!/usr/bin/env python3
"""Execute the committed Phase III one-shot final plan after qualified validation."""
import hashlib
import json
import os
from pathlib import Path
import subprocess
import time

ROOT = Path(__file__).resolve().parents[1]
OUT = ROOT / "results/phase3/final"


def sha(path):
    return hashlib.sha256(path.read_bytes()).hexdigest()


def main():
    plan = OUT / "configuration.jsonl"
    freeze_path = OUT / "frozen-manifest.json"
    output = OUT / "runs.jsonl"
    if not plan.is_file() or not freeze_path.is_file():
        raise SystemExit("the committed final freeze is missing")
    freeze = json.loads(freeze_path.read_text())
    source_revision = subprocess.check_output(["git", "rev-parse", "HEAD^"], cwd=ROOT, text=True).strip()
    decision_path = ROOT / "results/phase3/validation/selection-decision.json"
    if (freeze.get("codeRevision") != source_revision
            or sha(plan) != freeze["finalPlanSha256"]
            or sha(decision_path) != freeze["validationDecisionSha256"]
            or sha(ROOT / "experiments/phase3-final-protocol.json") != freeze["protocolSha256"]
            or sha(ROOT / "results/phase3/evidence/r3-selected-candidates.json")
               != freeze["selectedR3ParametersSha256"]):
        raise SystemExit("source, protocol, validation decision or frozen final plan checksum mismatch")
    if freeze.get("eligible") is not True or freeze.get("validationDecision") != "QUALIFIED":
        raise SystemExit("Phase III validation freeze does not qualify final evaluation")
    if freeze.get("finalSeedsNotYetStarted") is not True or output.exists():
        raise SystemExit("final evaluation already started; refusing repeat access")
    command = [str(Path(os.environ["JAVA_HOME"]) / "bin/java") if os.environ.get("JAVA_HOME") else "java",
               "-Xmx720m", "-cp", "target/classes:" + (ROOT / "target/classpath.txt").read_text().strip(),
               "com.marketmaker.application.ExperimentCli", "PHASE3_FINAL", str(plan), str(output), "4",
               str(freeze_path)]
    freeze["finalSeedsNotYetStarted"] = False
    freeze["executionStartedAtUtc"] = time.strftime("%Y-%m-%dT%H:%M:%SZ", time.gmtime())
    freeze["command"] = command
    freeze_path.write_text(json.dumps(freeze, indent=2) + "\n")
    started = time.monotonic()
    with (OUT / "execution.log").open("w") as log:
        result = subprocess.run(command, cwd=ROOT, stdout=log, stderr=subprocess.STDOUT, check=False)
    freeze["elapsedSeconds"] = time.monotonic() - started
    freeze["exitCode"] = result.returncode
    if output.exists():
        freeze["rawSha256"] = sha(output)
        freeze["rawBytes"] = output.stat().st_size
    freeze_path.write_text(json.dumps(freeze, indent=2) + "\n")
    print(json.dumps({"exitCode": result.returncode, "elapsedSeconds": freeze["elapsedSeconds"],
                      "rawSha256": freeze.get("rawSha256"), "rawBytes": freeze.get("rawBytes")}, indent=2))
    result.check_returncode()


if __name__ == "__main__":
    main()
