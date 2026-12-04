#!/usr/bin/env python3
"""Summarize causal prediction buckets using held-in validation seed blocks."""
import json
import random
import statistics
from collections import defaultdict
from pathlib import Path

source=Path("results/phase2/continuation/validation/runs.jsonl")
out=Path("results/phase2/completion/estimator-diagnostics.json")
groups=defaultdict(lambda:defaultdict(lambda:[0,0.0,0.0]))
for line in source.open():
    row=json.loads(line)
    if row["spec"]["simulation"]["strategy"] != "ADAPTIVE_SIDE_AWARE":continue
    seed=row["spec"]["simulation"]["seed"]
    for bucket in row["summary"]["directionalMarkoutDiagnostics"]:
        if bucket["axis"] != "predictedAdverseCents" or not bucket["fills"]:continue
        x=groups[bucket["bucket"]][seed]
        n=bucket["fills"]
        x[0]+=n
        x[1]+=n*bucket["meanSelectionCents"]
        x[2]+=n*bucket["meanPredictedAdverseCents"]
result=[]
for bucket,seeds in sorted(groups.items()):
    blocks=[(v[1]/v[0],v[2]/v[0]) for _,v in sorted(seeds.items())]
    rng=random.Random(900001)
    draws=sorted(statistics.mean(v[0] for v in rng.choices(blocks,k=len(blocks))) for _ in range(10000))
    result.append(dict(bucket=bucket,fillCount=sum(v[0] for v in seeds.values()),seedCount=len(blocks),
        meanSeedSelectionCents=statistics.mean(x[0] for x in blocks),
        meanSeedPredictionCents=statistics.mean(x[1] for x in blocks),
        selectionInterval95Cents=[draws[249],draws[9749]]))
out.write_text(json.dumps({"description":"Descriptive seed-block bootstrap; predictions recorded before outcomes; selection is not a P&L deduction", "buckets":result},indent=2)+"\n")
