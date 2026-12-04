#!/usr/bin/env python3
"""Collect already-executed Phase II checks into one machine-readable report."""
import glob
import json
from pathlib import Path
import xml.etree.ElementTree as ET

root=Path("results/phase2/completion")
def load(name):return json.loads((root/name).read_text())
suites=[ET.parse(path).getroot() for path in glob.glob("target/surefire-reports/TEST-*.xml")]
tests={name:sum(int(s.get(name,"0")) for s in suites) for name in ("tests","failures","errors","skipped")}
validation=load("validation-replay-r2/comparison.json")
audit=load("independent-audit.json")
profile=load("profile-financial-parity.json")
cold=load("make-run-r8-cold.json");warm=load("make-run-r8-warm.json")
stream=load("stream-backpressure.json")
sample=load("sample.json")
snapshots=[json.loads(line) for line in (root/"snapshot-overhead-r2.jsonl").read_text().splitlines()]
duration=[json.loads(line) for line in (root/"duration-20k-final/runs.jsonl").read_text().splitlines()]
browser=load("container-candidates-browser-qa-final-source.json")
full_browser=load("container-full-browser-qa-r2.json")
docker=(root/"docker-final-source.log").read_text()
frontend=(root/"frontend-final-r2.log").read_text()
decision=json.loads(Path("results/phase2/continuation/validation/selection-decision.json").read_text())
jmh=json.loads((root/"jmh-final.json").read_text())
checks={"java":tests["tests"]==75 and not any(tests[k] for k in ("failures","errors","skipped")),
        "validationReplay":validation["rows"]==1620 and not validation["mismatches"],
        "resultAudit":audit["rows"]==1920 and not audit["errors"],
        "profileParity":profile["rows"]==279 and not profile["mismatches"],
        "coldUnderThreeMinutes":cold.get("exitCode")==0 and cold["seconds"]<180,
        "warm":warm.get("exitCode")==0,
        "sampleInvariants":sample["summary"]["invariantsVerified"] and sample["deterministicReplay"],
        "snapshotParity":len(snapshots)==5 and not (root/"snapshot-overhead-r2.log").read_text().strip(),
        "p999Measured":len(duration)==5 and all("p999" in row["stepLatencyNanos"] and row["summary"]["invariantsVerified"] for row in duration),
        "streaming":stream["overflowStatus"]==429 and stream["financialOutputsMatch"],
        "candidateBrowser":not browser["errors"],
        "docker": "engine-1 Healthy" in docker and "dashboard-1 Started" in docker,
        "frontend": "ℹ pass 3" in frontend and "ℹ fail 0" in frontend,
        "sevenViews":len(full_browser["accessibility"])==7 and not full_browser["consoleErrors"] and all(not view["violations"] for view in full_browser["accessibility"]),
        "jmh":len(jmh)==3 and all(len(x["primaryMetric"]["rawData"])==2 for x in jmh),
        "decision":decision["decision"]=="RETAIN_CONTROL" and not decision["finalAccessed"]}
report=dict(simulationSourceRevision="a2289ec0d4e0f731fcb22ace8eee972428d9ab8f",tests=tests,
    checks=checks,cold=cold,warm=warm,validationReplay=validation,resultAudit={"rows":audit["rows"],"errors":audit["errors"]},
    profileParity=profile,streaming=stream,validationDecision=decision,
    browserChecks=browser["checks"],fullBrowserChecks=full_browser["checks"],
    outstandingExternal=["official Yubi tournament protocol and asset rules", "submission deadline date and reviewer access"],
    limitations=["synthetic research data", "manual screen-reader audit not performed", "JMH results reflect shared-host contention"])
(root/"verification.json").write_text(json.dumps(report,indent=2)+"\n")
print(json.dumps(checks,indent=2))
if not all(checks.values()):raise SystemExit(1)
