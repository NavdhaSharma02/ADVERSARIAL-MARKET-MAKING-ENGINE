#!/usr/bin/env python3
"""Measure whole-process CPU and peak RSS for fixed-duration arrival cases."""
import json
import os
from pathlib import Path
import subprocess
import time

out=Path(os.environ.get("AMME_PROCESS_OUTPUT", "results/phase2/completion/process-measurements-r3"))
out.mkdir(parents=True,exist_ok=True)
source=Path("results/phase2/continuation/systems/configuration.jsonl")
plans=[json.loads(line) for line in source.open()]
records=[]
revision=subprocess.check_output(["git","rev-parse","HEAD"],text=True).strip()
for model in ("REFRESH_V1","PERSISTENT_V2"):
    for intensity in (1,5,10):
        spec=next(s for s in plans if s["cell"]==f"{model}/MIXED/arrivals{intensity}" and s["simulation"]["seed"]==50001)
        spec["revision"]=revision
        spec["market"].update(competitorPlacementLatency=None,competitorCancellationLatency=None)
        spec["features"]["symmetricDefense"]=False
        label=f"{model}-{intensity}x"
        plan=out/f"{label}-plan.jsonl"
        result=out/f"{label}-result.jsonl"
        plan.write_text(json.dumps(spec)+"\n")
        java=str(Path(os.environ["JAVA_HOME"])/"bin/java") if os.environ.get("JAVA_HOME") else "java"
        cp="target/classes:"+Path("target/classpath.txt").read_text().strip()
        start=time.monotonic()
        with (out/f"{label}.log").open("w") as log:
            process=subprocess.Popen([java,"-Xmx512m","-cp",cp,"com.marketmaker.application.ExperimentCli","SYSTEMS",str(plan),str(result),"1"],stdout=log,stderr=subprocess.STDOUT)
            _, status, usage=os.wait4(process.pid,0)
        elapsed=time.monotonic()-start
        code=os.waitstatus_to_exitcode(status)
        records.append(dict(model=model,arrivalsPerStep=intensity,elapsedSeconds=elapsed,
                            userCpuSeconds=usage.ru_utime,systemCpuSeconds=usage.ru_stime,
                            cpuPercentOfOneCore=100*(usage.ru_utime+usage.ru_stime)/elapsed,
                            maxRssKiB=usage.ru_maxrss,exitCode=code))
        if code:raise SystemExit(f"{label}: exit {code}")
(out/"process-metrics.json").write_text(json.dumps(records,indent=2)+"\n")
