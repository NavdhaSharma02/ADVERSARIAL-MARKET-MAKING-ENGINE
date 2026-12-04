#!/usr/bin/env python3
"""Package and verify all available Phase II evidence without overwriting prior archives."""
import argparse
import hashlib
import json
import os
from pathlib import Path
import shutil
import subprocess
import tempfile
import zipfile

ROOT = Path(__file__).resolve().parents[1]
BASELINE = "8f7d346fd915c533cc655433154b357b43a99009"
ATTACHMENTS = Path("/home/aayushdwivedi/.t3/userdata/attachments")


def sha256(path):
    digest = hashlib.sha256()
    with path.open("rb") as stream:
        while chunk := stream.read(1024 * 1024):
            digest.update(chunk)
    return digest.hexdigest()


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--output-dir", type=Path, default=ROOT.parent)
    parser.add_argument("--suffix", default="R3")
    parser.add_argument("--assessment", type=Path, default=ATTACHMENTS / "ca3cf194-80ef-4e3c-8462-d41608eac820-cbfe6775-2866-4ead-b744-47db158c1c2d-pdf.pdf")
    parser.add_argument("--specification", type=Path, default=ATTACHMENTS / "ca3cf194-80ef-4e3c-8462-d41608eac820-cc4a1652-e6a9-4960-a1a1-5b1ae4bcd6ba-txt.txt")
    parser.add_argument("--report", type=Path, default=Path("/home/aayushdwivedi/Downloads/report.md"))
    parser.add_argument("--research-report", type=Path, default=Path("/home/aayushdwivedi/Downloads/deep-research-report.md"))
    args = parser.parse_args()
    args.output_dir.mkdir(parents=True, exist_ok=True)
    complete = args.output_dir / f"AMME-Phase-II-Complete-{args.suffix}.zip"
    review = args.output_dir / f"AMME-Phase-II-Review-{args.suffix}.zip"
    report = args.output_dir / f"AMME-Phase-II-Archive-Verification-{args.suffix}.json"
    for path in (complete, review, report):
        if path.exists():
            raise SystemExit(f"Refusing to overwrite {path}")
    for path in (args.assessment, args.specification, args.report, args.research_report):
        if not path.is_file():
            raise SystemExit(f"Required evidence is missing: {path}")
    revision = subprocess.check_output(["git", "rev-parse", "HEAD"], cwd=ROOT, text=True).strip()
    excluded = {".git", ".tools", "target", "node_modules", ".next", "__pycache__"}
    files = {}
    for base, directories, names in os.walk(ROOT, followlinks=False):
        directories[:] = [name for name in directories if name not in excluded and not (Path(base) / name).is_symlink()]
        for name in names:
            path = Path(base) / name
            if path.is_symlink() or name == ".jqwik-database":
                continue
            if name.startswith(".env") and name != ".env.example":
                continue
            files[str(path.relative_to(ROOT))] = path
    with tempfile.TemporaryDirectory(prefix="amme-phase2-package-") as temp:
        temp = Path(temp)
        bundle = temp / "history.bundle"
        subprocess.run(["git", "bundle", "create", str(bundle), "--all"], cwd=ROOT, check=True)
        bundle_check = subprocess.run(["git", "bundle", "verify", str(bundle)], cwd=ROOT, text=True, capture_output=True, check=True)
        (temp / "bundle-verification.txt").write_text(bundle_check.stdout + bundle_check.stderr)
        with (temp / "source-diff.patch").open("wb") as stream:
            subprocess.run(["git", "diff", "--binary", BASELINE, "HEAD"], cwd=ROOT, stdout=stream, check=True)
        (temp / "git-log.txt").write_text(subprocess.check_output(["git", "log", "--all", "--decorate", "--oneline"], cwd=ROOT, text=True))
        (temp / "git-status.txt").write_text(subprocess.check_output(["git", "status", "--short", "--branch"], cwd=ROOT, text=True))
        files.update({"evidence/original-yubi-assessment.pdf": args.assessment,
                      "evidence/phase2-original-specification.txt": args.specification,
                      "evidence/reference-report.md": args.report,
                      "evidence/deep-research-report.md": args.research_report,
                      "git/history.bundle": bundle, "git/source-diff-from-phase1.patch": temp / "source-diff.patch",
                      "git/log.txt": temp / "git-log.txt", "git/status.txt": temp / "git-status.txt",
                      "git/bundle-verification.txt": temp / "bundle-verification.txt"})
        entries = [{"path": name, "size": path.stat().st_size, "sha256": sha256(path)} for name, path in sorted(files.items())]
        manifest = {"sourceRevision": revision, "simulationSourceRevision": "a2289ec0d4e0f731fcb22ace8eee972428d9ab8f",
                    "validationDecision": "RETAIN_CONTROL", "finalSeedRangeAccessed": False,
                    "scope": "Both archives contain the same complete available source and evidence.",
                    "excluded": ["Git working directory, represented by a verified bundle", "build and dependency caches", "local environment files other than examples"],
                    "unavailable": ["held-out final results because validation gates failed", "official tournament protocol", "manual screen-reader assessment"],
                    "files": entries}
        manifest_path = temp / "ARCHIVE_MANIFEST.json"
        manifest_path.write_text(json.dumps(manifest, indent=2) + "\n")
        files["ARCHIVE_MANIFEST.json"] = manifest_path
        checksum_path = temp / "SHA256SUMS"
        checksum_path.write_text("".join(f"{sha256(path)}  {name}\n" for name, path in sorted(files.items())))
        files["SHA256SUMS"] = checksum_path
        with zipfile.ZipFile(complete, "x", compression=zipfile.ZIP_DEFLATED, compresslevel=6, allowZip64=True) as archive:
            for name, path in sorted(files.items()):
                archive.write(path, arcname="AMME/" + name)
        shutil.copyfile(complete, review)
        verified = []
        for path in (complete, review):
            with zipfile.ZipFile(path) as archive:
                bad = archive.testzip()
                if bad:
                    raise RuntimeError(f"CRC failure: {bad}")
                for entry in entries:
                    digest = hashlib.sha256()
                    with archive.open("AMME/" + entry["path"]) as stream:
                        while chunk := stream.read(1024 * 1024):
                            digest.update(chunk)
                    if digest.hexdigest() != entry["sha256"]:
                        raise RuntimeError(f"Checksum mismatch: {entry['path']}")
                if hashlib.sha256(archive.read("AMME/ARCHIVE_MANIFEST.json")).hexdigest() != sha256(manifest_path):
                    raise RuntimeError("Checksum mismatch: ARCHIVE_MANIFEST.json")
            verified.append({"path": str(path), "files": len(files), "bytes": path.stat().st_size,
                             "sha256": sha256(path), "verified": True})
        report.write_text(json.dumps(verified, indent=2) + "\n")
        print(json.dumps(verified, indent=2))


if __name__ == "__main__":
    main()
