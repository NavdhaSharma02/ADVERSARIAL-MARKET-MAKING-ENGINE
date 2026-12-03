#!/usr/bin/env python3
"""Destructively clears only generated target; preserves all user source/results."""
import json,os,shutil,subprocess,time
from pathlib import Path
root=Path(__file__).resolve().parents[1];os.chdir(root)
home=root/".tools/cold-maven-home";repo=root/".tools/cold-m2"
if home.exists() or repo.exists():raise SystemExit("Cold cache already exists: remove only these task-owned caches explicitly before repeating")
shutil.rmtree(root/"target",ignore_errors=True)
env=os.environ.copy();env["MAVEN_USER_HOME"]=str(home);env["MAVEN_ARGS"]="-Dmaven.repo.local="+str(repo)
reports=[]
for name in ["cold","warm"]:
 start=time.perf_counter()
 with open(root/f"results/{name}-run.log","w") as log:
  try:r=subprocess.run(["make","run"],env=env,stdout=log,stderr=subprocess.STDOUT,timeout=300);code=r.returncode
  except subprocess.TimeoutExpired:code=124
 elapsed=time.perf_counter()-start
 reports.append({"kind":name,"seconds":elapsed,"exitCode":code,"under180Seconds":code==0 and elapsed<180,"command":"make run","cache":"empty Maven distribution+artifact cache" if name=="cold" else "same cached distribution+artifacts and target"})
 print(reports[-1],flush=True)
 if code:break
Path("results/build-timings.json").write_text(json.dumps({"prerequisites":"Java21 installed; make/curl/unzip and internet available. JDK installation excluded. Fresh project Maven distribution/artifact caches for cold run; OS/network caches not controlled. Shared interactive Linux host.","environmentOverrides":{"MAVEN_USER_HOME":".tools/cold-maven-home","MAVEN_ARGS":"-Dmaven.repo.local=.tools/cold-m2"},"runs":reports},indent=2))
assert len(reports)==2 and all(r["exitCode"]==0 for r in reports)
