#!/usr/bin/env python3
"""Create auditable Orchid source, evidence, and complete delivery archives."""
from __future__ import annotations

import hashlib
import json
import pathlib
import re
import subprocess
import tempfile
import zipfile

ROOT = pathlib.Path(__file__).resolve().parents[1]
BASE = "7ba48698c6fb50899c93c6483ed534fc7801b6d7"
OUTPUTS = {
    "review": ROOT / "ORCHID-Reviewer-Evidence.zip",
    "source": ROOT / "ORCHID-Source.zip",
    "complete": ROOT / "ORCHID-Complete-Delivery.zip",
}
METADATA = ROOT / "ORCHID-Archive-Verification.json"
EXCLUDED_PARTS = {".git", ".next", "node_modules", "target", "build", "dist", ".cache", ".tools", "runs", "__pycache__"}
SECRET_NAMES = {".env", ".env.local", ".env.production", "credentials.json", "id_rsa", "id_ed25519"}
SOURCE_ROOTS = ["src", "tests", "configs", "experiments", "sample-data", "dashboard/app", "dashboard/lib", "dashboard/tests", "dashboard/public", "scripts"]
SOURCE_FILES = [
    ".dockerignore", "Dockerfile", "docker-compose.yml", "Makefile", "pom.xml", "mvnw", "mvnw.cmd",
    ".mvn/wrapper/maven-wrapper.properties", "README.md", "SUBMISSION.md", "LICENSE",
    "dashboard/package.json", "dashboard/package-lock.json", "dashboard/next.config.ts",
    "dashboard/tsconfig.json", "dashboard/postcss.config.mjs", "dashboard/.dockerignore",
    "results/benchmark.json", "results/phase2/continuation/publication.json",
    "results/phase3/validation/selection-decision.json", "results/phase3/final/decision.json",
    "results/phase3/final/frozen-manifest.json",
]
REVIEW_FILES = [
    "README.md", "SUBMISSION.md", "docs/assessment/VIT X Yubi Assignment.pdf",
    "docs/ARCHITECTURE.md", "docs/ASSESSMENT_REQUIREMENTS.md", "docs/FINAL_AUDIT.md",
    "docs/FINAL_DELIVERY_REPORT.md", "docs/RELEASE_CLOSURE_TRACKER.md",
    "docs/RELEASE_CLOSURE_VERIFICATION.md", "docs/PHASE3_EVIDENCE_INDEX.md",
    "docs/PHASE3_VERIFICATION.md", "deliverables/README.md", "deliverables/COORDINATOR_SUBMISSION.md",
    "deliverables/SUBMISSION_CHECKLIST.md", "deliverables/FINAL_RELEASE_NOTES.md",
    "deliverables/FINAL_VERIFICATION_REPORT.md", "deliverables/ASSESSMENT_COMPLIANCE.md",
    "deliverables/TECHNICAL_DEMO_GUIDE.md", "deliverables/FINAL_GIT_INFO.txt",
    "deliverables/browser-qa.json", "deliverables/ORCHID-source-diff.patch",
    "results/orchid-final/task-status.json", "results/orchid-final/verification.json",
    "results/phase2/completion/verification.json", "results/phase2/completion/independent-audit.json",
    "results/phase3/validation/aggregate.json", "results/phase3/validation/selection-decision.json",
    "results/phase3/validation/paired-differences.csv", "results/phase3/validation/frozen-manifest.json",
    "results/phase3/final/aggregate.json", "results/phase3/final/decision.json",
    "results/phase3/final/paired-differences.csv", "results/phase3/final/frozen-manifest.json",
    "results/phase3/evidence/release-closure/manifest.json",
    "results/phase3/evidence/release-closure/validation-runs.jsonl.gz",
    "results/phase3/evidence/release-closure/final-runs.jsonl.gz",
]
SOURCE_PATCH_PATHS = [
    ".dockerignore", "Dockerfile", "docker-compose.yml", "Makefile", "pom.xml", ".mvn", "mvnw", "mvnw.cmd",
    "src", "tests", "dashboard/app", "dashboard/lib", "dashboard/tests", "dashboard/public",
    "dashboard/package.json", "dashboard/package-lock.json", "dashboard/next.config.ts",
    "dashboard/tsconfig.json", "dashboard/postcss.config.mjs", "dashboard/.dockerignore",
    "configs", "scripts/check_submission.py", "results/phase3/final/PromotedStrategyPreset.json",
]


def git(*args: str, binary: bool = False):
    return subprocess.check_output(["git", *args], cwd=ROOT, text=not binary)


def sha_bytes(value: bytes) -> str:
    return hashlib.sha256(value).hexdigest()


def sha_file(path: pathlib.Path) -> str:
    h = hashlib.sha256()
    with path.open("rb") as stream:
        for block in iter(lambda: stream.read(1024 * 1024), b""):
            h.update(block)
    return h.hexdigest()


def safe_file(path: pathlib.Path) -> bool:
    try:
        relative = path.relative_to(ROOT)
    except ValueError:
        return False
    parts = relative.parts
    if any(part in EXCLUDED_PARTS for part in parts):
        return False
    if path.name in SECRET_NAMES or path.name.endswith((".pem", ".key", ".p12", ".pfx", ".jfr")):
        return False
    if path.name.endswith((".zip", ".bundle")):
        return False
    return path.is_file()


def tracked_paths() -> set[pathlib.Path]:
    raw = git("ls-files", "-z")
    return {ROOT / value for value in raw.split("\0") if value}


def paths_under(*roots: str) -> set[pathlib.Path]:
    files: set[pathlib.Path] = set()
    for root in roots:
        folder = ROOT / root
        if folder.exists():
            files.update(p for p in folder.rglob("*") if p.is_file())
    return files


def payload_map(paths: set[pathlib.Path]) -> dict[str, pathlib.Path]:
    return {p.relative_to(ROOT).as_posix(): p for p in paths if safe_file(p)}


def put_bytes(name: str, value: bytes, payloads: dict[str, bytes | pathlib.Path]):
    payloads[name] = value


def make_manifest(kind: str, revision: str, payloads: dict[str, bytes | pathlib.Path]):
    records = []
    for name, value in sorted(payloads.items()):
        if isinstance(value, bytes):
            size, digest = len(value), sha_bytes(value)
        else:
            size, digest = value.stat().st_size, sha_file(value)
        records.append({"path": name, "sizeBytes": size, "sha256": digest})
    manifest = {
        "schema": "ORCHID_ARCHIVE_MANIFEST_V1",
        "archiveKind": kind,
        "sourceRevision": revision,
        "acceptedBase": BASE,
        "payloadCount": len(records),
        "payloads": records,
    }
    raw = (json.dumps(manifest, indent=2, sort_keys=True) + "\n").encode()
    sums = "".join(f"{row['sha256']}  {row['path']}\n" for row in records)
    sums += f"{sha_bytes(raw)}  ARCHIVE-MANIFEST.json\n"
    return manifest, raw, sums.encode()


def write_zip(destination: pathlib.Path, kind: str, revision: str, payloads: dict[str, bytes | pathlib.Path]):
    manifest, manifest_raw, sums = make_manifest(kind, revision, payloads)
    with zipfile.ZipFile(destination, "w", compression=zipfile.ZIP_DEFLATED, compresslevel=6, allowZip64=True) as archive:
        for name, value in sorted(payloads.items()):
            if isinstance(value, bytes):
                archive.writestr(name, value)
            else:
                archive.write(value, name)
        archive.writestr("ARCHIVE-MANIFEST.json", manifest_raw)
        archive.writestr("SHA256SUMS.txt", sums)
    return manifest, sha_file(destination), destination.stat().st_size, sha_bytes(manifest_raw)


def verify_zip(path: pathlib.Path) -> dict:
    with zipfile.ZipFile(path) as archive:
        bad = archive.testzip()
        if bad:
            raise RuntimeError(f"ZIP CRC failed at {bad}: {path.name}")
        manifest = json.loads(archive.read("ARCHIVE-MANIFEST.json"))
        if len([x for x in archive.namelist() if x == "ARCHIVE-MANIFEST.json"]) != 1:
            raise RuntimeError(f"duplicate or missing manifest in {path.name}")
        for row in manifest["payloads"]:
            payload = archive.read(row["path"])
            if len(payload) != row["sizeBytes"] or sha_bytes(payload) != row["sha256"]:
                raise RuntimeError(f"payload checksum mismatch in {path.name}: {row['path']}")
        return {"path": path.name, "sha256": sha_file(path), "sizeBytes": path.stat().st_size,
                "payloadCount": manifest["payloadCount"], "manifestVerified": True, "zipCrcVerified": True}


def main():
    revision = git("rev-parse", "HEAD").strip()
    if git("status", "--porcelain", "--untracked-files=no").strip():
        raise SystemExit("Commit intended tracked release files before packaging.")
    git("cat-file", "-e", f"{BASE}^{{commit}}")

    patch = git("diff", "--binary", f"{BASE}..{revision}", "--", *SOURCE_PATCH_PATHS)
    patch_path = ROOT / "deliverables/ORCHID-source-diff.patch"
    patch_path.write_text(patch)
    if not patch.strip():
        raise RuntimeError("source-only diff is empty")

    with tempfile.TemporaryDirectory(prefix="orchid-release-") as temp:
        bundle = pathlib.Path(temp) / "orchid-git-history.bundle"
        subprocess.run(["git", "bundle", "create", str(bundle), "--all"], cwd=ROOT, check=True,
                       stdout=subprocess.PIPE, stderr=subprocess.STDOUT, text=True)
        bundle_check = subprocess.run(["git", "bundle", "verify", str(bundle)], cwd=ROOT,
                                      stdout=subprocess.PIPE, stderr=subprocess.STDOUT, text=True)
        if bundle_check.returncode:
            raise RuntimeError(bundle_check.stdout)

        tracked = tracked_paths()
        source_paths = set()
        for relative in SOURCE_FILES:
            candidate = ROOT / relative
            if candidate.exists():
                source_paths.add(candidate)
        for root in SOURCE_ROOTS:
            source_paths |= paths_under(root)
        source = payload_map(source_paths & (tracked | source_paths))
        for relative in ["deliverables/screenshots/01-trading-overview.png", "dashboard/public/orchid-mark.svg"]:
            candidate = ROOT / relative
            if candidate.exists():
                source[relative] = candidate

        review_paths = {ROOT / p for p in REVIEW_FILES if (ROOT / p).is_file()}
        review_paths |= paths_under("deliverables/screenshots")
        review = payload_map(review_paths)
        review["release/source-diff-from-accepted-base.patch"] = patch.encode()
        review["release/source-checkpoint.txt"] = (
            f"Accepted base: {BASE}\nFinal local source revision: {revision}\n"
            f"Branch: {git('branch', '--show-current').strip()}\n"
        ).encode()

        complete_paths = set(tracked)
        # Add authentic, untracked experiment records omitted from the frozen source checkout.
        # Only evidence/data formats are included; duplicate screenshots, profiler binaries and logs are not.
        for directory in ["results/phase2", "results/phase3", "results/release-closure", "results/orchid-final"]:
            for path in paths_under(directory):
                if path.suffix.lower() in {".json", ".csv", ".jsonl", ".gz", ".txt", ".sha256"}:
                    complete_paths.add(path)
        complete_paths |= paths_under("deliverables")
        complete = payload_map(complete_paths)
        complete["release/source-diff-from-accepted-base.patch"] = patch.encode()
        complete["release/git-history.bundle"] = bundle
        complete["release/accepted-base.txt"] = (
            f"Accepted base: {BASE}\nFinal local source revision: {revision}\n"
            f"Branch: {git('branch', '--show-current').strip()}\n"
            "Final commit SHA is also recorded in the external archive verification metadata.\n"
        ).encode()

        results = {}
        for kind, payload in [("review", review), ("source", source), ("complete", complete)]:
            _, digest, size, manifest_digest = write_zip(OUTPUTS[kind], kind, revision, payload)
            results[kind] = {**verify_zip(OUTPUTS[kind]), "manifestSha256": manifest_digest}

        source_check = subprocess.run(["git", "worktree", "add", "--detach", str(pathlib.Path(temp) / "base"), BASE],
                                      cwd=ROOT, stdout=subprocess.PIPE, stderr=subprocess.STDOUT, text=True)
        if source_check.returncode:
            raise RuntimeError(source_check.stdout)
        check = subprocess.run(["git", "apply", "--check", str(patch_path)], cwd=pathlib.Path(temp) / "base",
                               stdout=subprocess.PIPE, stderr=subprocess.STDOUT, text=True)
        subprocess.run(["git", "worktree", "remove", "--force", str(pathlib.Path(temp) / "base")], cwd=ROOT,
                       stdout=subprocess.PIPE, stderr=subprocess.STDOUT, text=True)
        if check.returncode:
            raise RuntimeError(f"source diff fails git apply --check: {check.stdout}")

        required = ["README.md", "SUBMISSION.md", "Dockerfile", "src/", "tests/", "deliverables/screenshots/01-trading-overview.png"]
        for required_path in required:
            if required_path.endswith("/"):
                found = any(name.startswith(required_path) for name in complete)
            else:
                found = required_path in complete
            if not found:
                raise RuntimeError(f"complete package missing required path {required_path}")
        if OUTPUTS["review"].stat().st_size >= OUTPUTS["complete"].stat().st_size:
            raise RuntimeError("review archive must be smaller than complete archive")

        metadata = {
            "schema": "ORCHID_FINAL_ARCHIVE_VERIFICATION_V1",
            "sourceRevision": revision,
            "acceptedBase": BASE,
            "branch": git("branch", "--show-current").strip(),
            "trackedWorkingTreeCleanAtPackaging": True,
            "archives": results,
            "sourceDiff": {"path": "deliverables/ORCHID-source-diff.patch", "base": BASE,
                           "head": revision, "sha256": sha_file(patch_path), "applyCheckExitCode": check.returncode},
            "gitBundle": {"includedInComplete": True, "verificationExitCode": bundle_check.returncode,
                          "sha256": sha_file(bundle), "sizeBytes": bundle.stat().st_size},
            "reviewSmallerThanComplete": True,
            "requiredFiles": {name: True for name in required},
            "securityExclusions": ["dependency directories", "build output", "local runs", "ZIP archives", "private keys and credential files"],
            "limitations": ["No public download URL or external reviewer access is claimed.",
                            "No remote push or official submission was performed.",
                            "The commit SHA cannot be embedded in its own committed contents; this generated metadata records it externally."],
        }
        METADATA.write_text(json.dumps(metadata, indent=2, sort_keys=True) + "\n")
        print(json.dumps(metadata, indent=2))


if __name__ == "__main__":
    main()
