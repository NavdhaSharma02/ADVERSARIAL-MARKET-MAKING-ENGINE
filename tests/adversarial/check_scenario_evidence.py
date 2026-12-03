#!/usr/bin/env python3
import json,math
from collections import Counter
from pathlib import Path
p=json.loads(Path("results/benchmark.json").read_text())
assert Counter(r["group"] for r in p["rows"])=={"out-of-sample":225,"defense-ablation":5,"delayed-execution":5,"higher-fees":5,"individual-opponent":27,"component-ablation":12}
for row in p["rows"]+p["scale"]:
 s=row["summary"];assert s["invariantsVerified"]
 assert s["pnl"]==s["finalEquity"]-s["initialEquity"]==s["realizedPnl"]+s["unrealizedPnl"]-s["fees"]
 assert 0<=s["inventory"]<=200 and s["fees"]>=0 and s["historySamples"]<=2000
 assert row["latencyP50Ns"]<=row["latencyP95Ns"]<=row["latencyP99Ns"]
 assert row["latencyP999Ns"] is None if row["config"]["steps"]<10000 else row["latencyP999Ns"]>=row["latencyP99Ns"]
 assert s["fillRate"] is None or 0<=s["fillRate"]<=1
 d=s["detection"];assert sum(d[k] for k in ["truePositives","falsePositives","trueNegatives","falseNegatives"])==row["config"]["steps"]
print("PASS: 279 scenario + 6 scale rows, financial reconciliation, limits, censoring/percentile/detection evidence")
