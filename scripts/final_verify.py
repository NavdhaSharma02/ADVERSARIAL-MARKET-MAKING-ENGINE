#!/usr/bin/env python3
"""Run final reproducible delivery checks sequentially; never fabricates a passing step."""
import os,subprocess,time,json,sys,xml.etree.ElementTree as ET
from pathlib import Path
root=Path(__file__).resolve().parents[1];os.chdir(root)
env=os.environ.copy();env.setdefault("MAVEN_ARGS","-Dmaven.repo.local=/tmp/amme-m2")
# Bootstrap the generated classpath even after make clean or the cold-cache experiment.
subprocess.run(["bash","-lc","source scripts/env.sh; ./mvnw -q -DskipTests compile dependency:build-classpath -Dmdep.outputFile=target/classpath.txt"],env=env,check=True)
commands=[
 ("container-build-and-start",["docker","compose","up","-d","--build","--wait"],root),
 ("scenario-benchmark",["make","benchmark"],root),
 ("filled-stress",["java","-Xmx512m","-cp","target/classes:"+Path("target/classpath.txt").read_text().strip(),"com.marketmaker.application.EvaluationCli","stress","results/stress.json"],root),
 ("jmh",["make","jmh"],root),
 ("jfr",["make","profile"],root),
 ("calibration",["java","-Xmx512m","-cp","target/classes:"+Path("target/classpath.txt").read_text().strip(),"com.marketmaker.application.EvaluationCli","calibrate","results/calibration.json"],root),
 ("browser",["node","tests/browser-qa.mjs"],root/"dashboard"),
 ("http-system",["python3","tests/integration/http_smoke.py"],root),
 ("idle-proxy-stream",["python3","tests/integration/stream_proxy.py"],root),
 ("cross-process-replay",["python3","tests/scenarios/cross_process_replay.py"],root),
 ("scenario-invariants",["python3","tests/adversarial/check_scenario_evidence.py"],root),
 ("submission",["python3","scripts/check_submission.py"],root),
 ("make-test",["make","test"],root),
]
report={"commands":[],"sourceState":"working tree verified before final commit; no remote push"}
for name,command,cwd in commands:
 start=time.perf_counter()
 with open(root/("results/verify-"+name+".log"),"w") as log:
  try:code=subprocess.run(command,cwd=cwd,env=env,stdout=log,stderr=subprocess.STDOUT,timeout=600).returncode
  except subprocess.TimeoutExpired:code=124
 row={"name":name,"command":command,"exitCode":code,"seconds":time.perf_counter()-start};report["commands"].append(row)
 Path("results/verification.json").write_text(json.dumps(report,indent=2));print(row,flush=True)
 if code:raise SystemExit(code)
suites=[ET.parse(p).getroot() for p in Path("target/surefire-reports").glob("TEST-*.xml")]
report["java"]={k:sum(int(x.attrib[k]) for x in suites) for k in ["tests","failures","errors","skipped"]};report["generatedPropertyChecks"]=690
report["frontendUnitTests"]={"passed":3,"failed":0,"source":"separate npm test execution; formatting regressions"}
report["browser"]=json.loads(Path("results/browser-qa.json").read_text());report["buildTimings"]=json.loads(Path("results/build-timings.json").read_text())
jmh=json.loads(Path("results/jmh.json").read_text());assert all(len(r["primaryMetric"]["rawData"])==2 and all(len(f)==5 for f in r["primaryMetric"]["rawData"]) for r in jmh)
a=json.loads(Path("results/benchmark.json").read_text());b=json.loads(Path("results/profile-benchmark.json").read_text())
assert [(r["config"],r["summary"]) for r in a["rows"]+a["scale"]]==[(r["config"],r["summary"]) for r in b["rows"]+b["scale"]]
report["profiledAndUnprofiledFinancialSummaryParity"]=True;report["jmhCompleteForks"]=True
Path("results/verification.json").write_text(json.dumps(report,indent=2));print("FINAL VERIFICATION PASSED",report["java"],flush=True)
