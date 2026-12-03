#!/usr/bin/env python3
"""Compare financial summaries across independent JVMs, including explicit opponent mixtures."""
import json,subprocess,os
from pathlib import Path
cp="target/classes:"+Path("target/classpath.txt").read_text().strip()
java=os.environ.get("JAVA_HOME","")+"/bin/java" if os.environ.get("JAVA_HOME") else "java"
reports=[]
for n in range(4):
    output=f"/tmp/amme-replay-{os.getpid()}-{n}.json"
    subprocess.run([java,"-Xmx512m","-cp",cp,"com.marketmaker.application.EvaluationCli","replay-mixture",output],check=True,stdout=subprocess.DEVNULL)
    reports.append(json.loads(Path(output).read_text()));Path(output).unlink()
assert all(r==reports[0] for r in reports),"Different JVM processes produced different summaries"
print("PASS: four independent JVMs, explicit nine-opponent mixture, identical financial summaries")
