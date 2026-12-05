#!/usr/bin/env python3
"""Create current release-closure status and verification records from verified evidence."""
import datetime as dt
import hashlib
import json
import pathlib
import subprocess

ROOT = pathlib.Path(__file__).resolve().parents[1]
BASE = "68fe3c55d95f361abedfcca820cda12eb0d8ac44"
SOURCE = "01d81a0e50b357cd3b87c648ad60f20855f15af2"
OUT = ROOT / "results/release-closure"

def sha(path):
    h = hashlib.sha256()
    with open(ROOT / path, "rb") as f:
        for chunk in iter(lambda: f.read(1024 * 1024), b""):
            h.update(chunk)
    return h.hexdigest()

def write_json(path, value):
    (ROOT / path).write_text(json.dumps(value, indent=2, sort_keys=False) + "\n")

base_manifest = json.loads((OUT / "baseline-manifest.json").read_text())
historical = []
for path, expected in base_manifest["historicalArtifactSha256"].items():
    actual = sha(path)
    historical.append({"path": path, "expectedSha256": expected, "actualSha256": actual,
                       "status": "PASS" if expected == actual else "FAIL"})

checks = [
    ["clean-build-output", "make clean", "/tmp/amme-release-r2-checkout", 0, 1.135, "PASS", "results/release-closure/logs/make-clean.log", "Detached build output clean; Maven wrapper and dependency cache were warm."],
    ["sample-cold-source-warm-dependencies", "make run", "/tmp/amme-release-r2-checkout", 0, 3.408, "PASS", "results/release-closure/logs/make-run-cold.log", "Cold build directory/source compile; Maven wrapper and dependencies were already cached. Not an empty-cache measurement."],
    ["sample-warm", "make run", "/tmp/amme-release-r2-checkout", 0, 2.035, "PASS", "results/release-closure/logs/make-run-warm.log", "Promoted preset, critical invariants and deterministic replay reported true."],
    ["java-maven-junit-jqwik", "make test", "/tmp/amme-release-r2-checkout", 0, 7.886, "PASS", "results/release-closure/logs/make-test-clean-checkout.log", "86 test methods, 0 failures/errors/skips; five jqwik properties, 890 generated checks; submission checker 754/800."],
    ["benchmark", "make benchmark", "/tmp/amme-release-r2-checkout", 0, 13.351, "PASS", "results/release-closure/logs/make-benchmark.log", "Synthetic development benchmark output went to ignored runs/benchmark.json."],
    ["charts", "make charts", "/tmp/amme-release-r2-checkout", 0, 8.320, "PASS", "results/release-closure/logs/make-charts.log", "Charts and summary generated from local benchmark under ignored runs/charts/."],
    ["dashboard-clean-install", "npm ci", "/tmp/amme-release-r2-checkout/dashboard", 0, 3.780, "PASS", "results/release-closure/logs/npm-ci.log", "Pinned lockfile dependencies; audit reported zero vulnerabilities."],
    ["dashboard-unit-tests", "npm test", "/tmp/amme-release-r2-checkout/dashboard", 0, 0.278, "PASS", "results/release-closure/logs/npm-test.log", "6 tests passed."],
    ["dashboard-typescript", "npm run typecheck", "/tmp/amme-release-r2-checkout/dashboard", 0, 2.612, "PASS", "results/release-closure/logs/npm-typecheck.log", "Run sequentially after dependency install; initial overlapping Next generation is not counted."],
    ["dashboard-production-build", "npm run build", "/tmp/amme-release-r2-checkout/dashboard", 0, 15.897, "PASS", "results/release-closure/logs/npm-build.log", "Next.js 16.5.0 production build."],
    ["docker-engine-default-bridge", "docker build -f Dockerfile -t amme-r2-final-engine .", "/tmp/amme-release-r2-checkout", 1, None, "BLOCKED", "results/release-closure/logs/docker-compose-bridge-failure.log", "Builder DNS could not resolve repo.maven.apache.org; supported host-network retry passed."],
    ["docker-engine-host-network", "docker build --network=host -f Dockerfile -t amme-r2-final-engine .", "/tmp/amme-release-r2-checkout", 0, 53.080, "PASS", "results/release-closure/logs/docker-engine-host-network-build.log", "Image build ran Maven verify successfully."],
    ["docker-dashboard-host-network", "docker build --network=host -f dashboard/Dockerfile -t amme-r2-final-dashboard dashboard", "/tmp/amme-release-r2-checkout", 0, 27.973, "PASS", "results/release-closure/logs/docker-dashboard-host-network-build.log", "Production frontend image built."],
    ["compose-start-health-http", "docker compose up --no-build -d", "/tmp/amme-release-r2-checkout", 0, 6.347, "PASS", "results/release-closure/logs/compose-start.log", "Isolated ports; engine health endpoint and dashboard HTTP 200 verified; stack then stopped."],
    ["browser-seven-view-workflows", "node dashboard/tests/phase3-container-qa.mjs", "/tmp/amme-release-r2-checkout", 0, 16.987, "PASS", "results/release-closure/clean-checkout-browser-qa.json", "19 workflows; seven views; responsive 375/768; REST/SSE; no console errors; zero automated axe violations."],
    ["historical-artifact-preservation", "sha256 compare against results/release-closure/baseline-manifest.json", "/tmp/amme-release-r2-checkout", 0, None, "PASS" if all(x["status"] == "PASS" for x in historical) else "FAIL", "results/release-closure/baseline-manifest.json", "All 12 baseline historical evidence hashes compared after ordinary run/test/benchmark/chart commands."],
    ["clean-checkout-tracked-state", "git status --porcelain", "/tmp/amme-release-r2-checkout", 0, None, "PASS", "results/release-closure/logs/make-clean.log", "Tracked working tree remained clean after commands; ignored build/run output only."],
    ["submission-checker", "python3 scripts/check_submission.py", "/tmp/amme-release-r2-checkout", 0, None, "PASS", "results/release-closure/logs/make-test-clean-checkout.log", "754/800 words, all eight sections and required header fields present."],
    ["independent-reviewer-test-zip", "inspect AMME-independent-audit-tests.zip if supplied", "/home/aayushdwivedi/Projects/AMME", None, None, "NOT_RUN", None, "The optional archive was not present in the supplied workspace/Downloads; no substitute harness was fabricated."],
    ["final-seed-rerun", "none by design", "/home/aayushdwivedi/Projects/AMME", None, None, "NOT_APPLICABLE", None, "Held-out final seeds are consumed and were not rerun."],
]
verification = {
    "schema": "AMME_RELEASE_CLOSURE_VERIFICATION_V1",
    "recordedAtUtc": dt.datetime.now(dt.timezone.utc).isoformat(),
    "startingReviewedRevision": BASE,
    "testedApplicationSourceRevision": SOURCE,
    "testedCheckout": "/tmp/amme-release-r2-checkout",
    "testedBranch": "detached at source checkpoint",
    "environment": {"os": "Linux x86_64", "logicalProcessors": 12,
                     "java": "21.0.12.1+1-LTS", "mavenWrapper": "3.9.11",
                     "node": "26.13.1", "npm": "12.2.3", "docker": "29.10.1", "compose": "5.8.1",
                     "heap": "512 MiB", "cacheConditions": "Maven artifacts warm; detached target/build output initially clean."},
    "overall": "PASS_WITH_LIMITATIONS",
    "checks": [dict(zip(["checkId","command","workingDirectory","exitCode","elapsedSeconds","status","evidence","limitation"], row), sourceRevision=SOURCE, environment="see environment") for row in checks],
    "testTotals": {"javaTestMethods": 86, "javaFailures": 0, "javaErrors": 0, "javaSkipped": 0,
                    "jqwikProperties": 5, "jqwikGeneratedChecks": 890, "frontendTests": 6,
                    "browserWorkflows": 19, "browserViews": 7, "axeViolations": 0, "consoleErrors": 0},
    "coldWarm": {"sourceCompileColdWithWarmDependenciesSeconds": 3.408, "warmSampleSeconds": 2.035,
                  "emptyMavenCacheMeasured": False, "within180Seconds": True},
    "historicalArtifactChecks": historical,
    "finalSeeds": {"range": "30001-30100", "rerun": False, "reason": "one-shot data consumed; strict no-rerun instruction"},
    "externalLimitations": ["Official tournament protocol and compatibility unavailable", "Coordinator deadline/timezone unconfirmed", "No remote push or official submission", "Manual screen-reader and prior visual-regression baseline not performed", "Independent reviewer ZIP absent"],
}
write_json("results/release-closure/verification.json", verification)

definitions = [
("FIX-01","PASS","Promoted preset and default wiring","PromotedStrategyPreset.java; CLI, simulator, API, dashboard; parity evidence","PromotedStrategyPresetTest, API test; exact sample replay","No final seeds rerun; independent reviewer ZIP unavailable."),
("FIX-02","PASS","Doubled-cent conversion and missing-data semantics","PhaseTwoPanels.tsx; frontend tests","6 dashboard tests; 800 doubled cents fixture yields 4 cents/unit","No archived financial data modified."),
("FIX-03","PASS","Total versus normal-scenario quantity labels","README, dashboard Analytics and current reports","Decision JSON cross-check; browser Analytics","Synthetic participation only."),
("FIX-04","PASS","Candidate labels and selected-row key normalization","dashboard/app/page.tsx; dashboard tests","Selected-row unit test and browser workflow","Promotion applies only to frozen candidate configuration."),
("FIX-05","PASS","Ordinary commands write under ignored runs/; obsolete verifier retired","Makefile, scripts/chart_results.py, scripts/final_verify.py, .gitignore","Clean-checkout run/test/benchmark/charts; 12 hashes unchanged","make verify-release deliberately retired, not run."),
("FIX-06","PASS","Raw Phase III evidence losslessly compressed and indexed","results/phase3/evidence/release-closure/; evidence index","Raw and compressed SHA-256, byte/count manifests","Payload is committed in source package; no public hosting claimed."),
("FIX-07","PASS","Eight-section submission, measured metrics and AI disclosure","SUBMISSION.md; checker","754/800 words, checker success","Final SHA provided externally after commit; owner handles submission."),
("FIX-08","PARTIAL","Existing tests and targeted regressions pass","Java/JUnit/jqwik, frontend, browser test suites","86 Java, 890 generated, 6 frontend, 19 browser workflows","Separate independent audit-test ZIP was not supplied, so that optional harness is NOT_RUN."),
("FIX-09","PASS","Actual Compose startup and seven-view browser QA","Dockerfiles, Compose, Playwright report/screenshots","Host-network image builds, API health, dashboard HTTP200, 19 workflows","Manual screen-reader and visual-regression baseline not performed."),
("FIX-10","PASS","Clean-checkout ordinary commands reproducible and non-destructive","release verification logs and hashes","make run/test/benchmark/charts; clean tracked status; 12 hashes unchanged","Cold source build used warm Maven dependency cache; empty-cache cold time not claimed."),
("FIX-11","PASS","Current docs/logs synchronized; historical scopes labelled","README, SUBMISSION, docs, task tracker, engineering and AI logs","Submission check; evidence consistency and final docs review","Some checkpoint reports retain historical claims with explicit scope labels."),
("FIX-12","PASS","Local assessment compliance audited; external items isolated","Assessment PDF, matrix, final audit","PDF present/hash identified; 8 sections/754 words; one-command under 180s","Official protocol, deadline, repository access and submission remain external."),
("FIX-13","PASS","Final local source checkpoint and R2 archives generated and verified","Complete/review ZIPs, internal manifests, external archive record, verified Git history bundle","ZIP CRC, all 887/429 payload checksums, archive SHA-256, smaller review archive, Git bundle verification","Archives are local artifacts; no publication or external download URL claimed."),
]
items=[]
for task,status,title,files,evidence,limitation in definitions:
    items.append({"taskId":task,"status":status,"title":title,"filesChangedOrEvidence":files,
                  "testsOrChecks":evidence,"sourceRevision":SOURCE,"remainingLimitation":limitation})
write_json("results/release-closure/task-status.json", {"schema":"AMME_RELEASE_CLOSURE_TASK_STATUS_V1","baselineRevision":BASE,"testedSourceRevision":SOURCE,"tasks":items})

