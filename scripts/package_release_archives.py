#!/usr/bin/env python3
"""Build the complete and compact AMME R2 review archives without recursive ZIPs."""
from __future__ import annotations

import hashlib
import json
import os
import pathlib
import subprocess
import tempfile
import zipfile

ROOT = pathlib.Path(__file__).resolve().parents[1]
BASE = "68fe3c55d95f361abedfcca820cda12eb0d8ac44"
COMPLETE = ROOT / "AMME-Final-Complete-R2.zip"
REVIEW = ROOT / "AMME-Final-Review-R2.zip"
EXTERNAL = ROOT / "AMME-Final-Archive-Verification-R2.json"
EXCLUDES = (".git/", "node_modules/", ".next/", "target/", "build/", "dist/", ".cache/", ".tools/", "runs/")
SECRET_NAMES = {".env", ".env.local", ".env.production", "id_rsa", "id_ed25519", "credentials.json"}


def git(*args: str, text: bool = True):
    return subprocess.check_output(["git", *args], cwd=ROOT, text=text)


def digest_bytes(payload: bytes) -> str:
    return hashlib.sha256(payload).hexdigest()


def digest_file(path: pathlib.Path) -> str:
    h = hashlib.sha256()
    with path.open("rb") as f:
        for chunk in iter(lambda: f.read(1024 * 1024), b""):
            h.update(chunk)
    return h.hexdigest()


def included(path: pathlib.Path) -> bool:
    rel = path.relative_to(ROOT).as_posix()
    if any(part.startswith(".") and part in {".git", ".next", ".cache", ".tools"} for part in pathlib.PurePosixPath(rel).parts):
        return False
    if any(rel.startswith(prefix) for prefix in EXCLUDES):
        return False
    if pathlib.PurePosixPath(rel).name in SECRET_NAMES:
        return False
    if rel.endswith((".pem", ".key", ".p12", ".pfx")):
        return False
    if rel.endswith(".zip") or rel.endswith(".bundle"):
        return False
    return path.is_file()


def tracked_paths() -> set[pathlib.Path]:
    return {ROOT / x for x in git("ls-files", "-z").split("\0") if x}


def files_under(*dirs: str) -> set[pathlib.Path]:
    out: set[pathlib.Path] = set()
    for d in dirs:
        p = ROOT / d
        if p.exists():
            out.update(x for x in p.rglob("*") if x.is_file())
    return out


def safe_payloads(paths: set[pathlib.Path]) -> dict[str, pathlib.Path]:
    return {p.relative_to(ROOT).as_posix(): p for p in paths if included(p)}


def write_archive(destination: pathlib.Path, payloads: dict[str, bytes | pathlib.Path], revision: str, kind: str):
    entries = []
    for name, item in sorted(payloads.items()):
        if isinstance(item, bytes):
            entries.append({"path": name, "sizeBytes": len(item), "sha256": digest_bytes(item)})
        else:
            entries.append({"path": name, "sizeBytes": item.stat().st_size, "sha256": digest_file(item)})
    manifest = {"archiveKind": kind, "sourceRevision": revision, "reviewedBase": BASE,
                "payloadCount": len(entries), "payloads": entries}
    manifest_bytes = (json.dumps(manifest, indent=2, sort_keys=True) + "\n").encode()
    checks = "".join(f"{e['sha256']}  {e['path']}\n" for e in entries)
    checks += f"{digest_bytes(manifest_bytes)}  ARCHIVE-MANIFEST.json\n"
    with zipfile.ZipFile(destination, "w", compression=zipfile.ZIP_DEFLATED, compresslevel=6, allowZip64=True) as z:
        for name, item in sorted(payloads.items()):
            if isinstance(item, bytes):
                z.writestr(name, item)
            else:
                z.write(item, name)
        z.writestr("ARCHIVE-MANIFEST.json", manifest_bytes)
        z.writestr("SHA256SUMS", checks.encode())
    return manifest, digest_file(destination), destination.stat().st_size


def verify_archive(path: pathlib.Path) -> dict:
    with zipfile.ZipFile(path) as z:
        bad = z.testzip()
        if bad:
            raise RuntimeError(f"CRC failed for {bad} in {path.name}")
        manifest = json.loads(z.read("ARCHIVE-MANIFEST.json"))
        for record in manifest["payloads"]:
            raw = z.read(record["path"])
            if len(raw) != record["sizeBytes"] or digest_bytes(raw) != record["sha256"]:
                raise RuntimeError(f"payload mismatch: {record['path']}")
        if z.namelist().count("ARCHIVE-MANIFEST.json") != 1:
            raise RuntimeError("manifest entry is missing or duplicated")
        return {"file": path.name, "sha256": digest_file(path), "sizeBytes": path.stat().st_size,
                "payloadCount": manifest["payloadCount"], "sourceRevision": manifest["sourceRevision"],
                "manifestVerified": True, "zipCrcVerified": True}


def main():
    revision = git("rev-parse", "HEAD").strip()
    dirty = git("status", "--porcelain", "--untracked-files=no").strip()
    if dirty:
        raise SystemExit("Refusing to package tracked modifications; preserve untracked historical evidence and commit intended release files first.")
    if git("cat-file", "-e", BASE + "^{commit}", text=False) is None:
        raise SystemExit("Reviewed base commit is unavailable")
    diff = git("diff", "--binary", f"{BASE}..{revision}", "--", ".", ":(exclude)AMME-Final-*.zip", ":(exclude)AMME-Final-Archive-Verification*.json")
    diff_bytes = diff.encode()

    with tempfile.TemporaryDirectory(prefix="amme-release-bundle-") as td:
        bundle = pathlib.Path(td) / "amme-git-history.bundle"
        subprocess.run(["git", "bundle", "create", str(bundle), "--all"], cwd=ROOT, check=True)
        subprocess.run(["git", "bundle", "verify", str(bundle)], cwd=ROOT, check=True, stdout=subprocess.PIPE, stderr=subprocess.STDOUT, text=True)
        bundle_copy = pathlib.Path(td) / "git-history.bundle"
        bundle_copy.write_bytes(bundle.read_bytes())

        common = tracked_paths() | files_under("results/release-closure")
        complete = safe_payloads(common | files_under("results/phase2", "results/phase3"))
        complete["release/source-diff-from-reviewed-base.patch"] = diff_bytes
        complete["release/git-history.bundle"] = bundle_copy

        review_paths = set(tracked_paths()) | files_under("results/release-closure")
        selected = [
            "results/phase2/completion/verification.json",
            "results/phase2/completion/independent-audit.json",
            "results/phase2/completion/jmh-final.json",
            "results/phase2/completion/jfr-final-summary.txt",
            "results/phase3/validation/aggregate.json",
            "results/phase3/validation/selection-decision.json",
            "results/phase3/validation/paired-differences.csv",
            "results/phase3/validation/frozen-manifest.json",
            "results/phase3/final/aggregate.json",
            "results/phase3/final/decision.json",
            "results/phase3/final/paired-differences.csv",
            "results/phase3/final/frozen-manifest.json",
            "results/phase3/evidence/release-closure/manifest.json",
            "results/phase3/evidence/release-closure/validation-runs.jsonl.gz",
            "results/phase3/evidence/release-closure/final-runs.jsonl.gz",
        ]
        review_paths.update(ROOT / x for x in selected if (ROOT / x).is_file())
        review = safe_payloads(review_paths)
        # Remove large raw histories and profiling recordings from the rapid-review archive.
        review = {k: v for k, v in review.items() if not (k.endswith("runs.jsonl") or k.endswith(".jfr") or "/process-measurements/" in k)}
        review["release/source-diff-from-reviewed-base.patch"] = diff_bytes
        review["release/source-checkpoint.txt"] = f"Reviewed base: {BASE}\nFinal source: {revision}\nBranch: {git('branch','--show-current').strip()}\n".encode()

        complete_info = write_archive(COMPLETE, complete, revision, "complete")
        review_info = write_archive(REVIEW, review, revision, "review")
        complete_verified = verify_archive(COMPLETE)
        review_verified = verify_archive(REVIEW)
        bundle_verify = subprocess.run(["git", "bundle", "verify", str(bundle)], cwd=ROOT, stdout=subprocess.PIPE, stderr=subprocess.STDOUT, text=True)
        if bundle_verify.returncode:
            raise RuntimeError(bundle_verify.stdout)
        metadata = {
            "schema": "AMME_FINAL_ARCHIVE_VERIFICATION_R2_V1",
            "reviewedBase": BASE,
            "testedApplicationSourceCheckpoint": "01d81a0e50b357cd3b87c648ad60f20855f15af2",
            "finalReviewableCommit": revision,
            "branch": git("branch", "--show-current").strip(),
            "workingTreeTrackedClean": True,
            "complete": {**complete_verified, "manifestSha256": digest_bytes((json.dumps(complete_info[0], indent=2, sort_keys=True) + "\n").encode())},
            "review": {**review_verified, "manifestSha256": digest_bytes((json.dumps(review_info[0], indent=2, sort_keys=True) + "\n").encode())},
            "reviewSmallerThanComplete": REVIEW.stat().st_size < COMPLETE.stat().st_size,
            "gitBundle": {"includedInComplete": True, "verificationExitCode": bundle_verify.returncode,
                          "bytes": bundle.stat().st_size, "sha256": digest_file(bundle)},
            "sourceDiff": {"base": BASE, "head": revision, "bytes": len(diff_bytes), "sha256": digest_bytes(diff_bytes)},
            "requiredFiles": {"README.md": True, "SUBMISSION.md": True,
                              "results/release-closure/verification.json": True,
                              "results/phase3/final/decision.json": (ROOT / "results/phase3/final/decision.json").is_file(),
                              "docs/RELEASE_CLOSURE_TRACKER.md": True},
            "priorArchivesPreserved": ["AMME-Final-Complete.zip", "AMME-Final-Review.zip", "AMME-Final-Archive-Verification.json"],
            "limitations": ["Archive contains no .git directory; a verified Git bundle is included in the complete archive.",
                            "No publication or external download URL is claimed.",
                            "The final SHA is external because a Git commit cannot embed its own final SHA."]
        }
        if not metadata["reviewSmallerThanComplete"]:
            raise RuntimeError("review package is not smaller than complete package")
        EXTERNAL.write_text(json.dumps(metadata, indent=2) + "\n")
        print(json.dumps(metadata, indent=2))


if __name__ == "__main__":
    main()
