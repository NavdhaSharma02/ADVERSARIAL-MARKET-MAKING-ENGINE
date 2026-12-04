#!/usr/bin/env python3
"""Render charts from saved Phase II validation and system measurements."""
import json
from pathlib import Path
import matplotlib
matplotlib.use("Agg")
import matplotlib.pyplot as plt

out=Path("results/phase2/completion")
validation=json.loads(Path("results/phase2/continuation/validation/aggregate.json").read_text())
labels=["ADAPTIVE_V2", "ADAPTIVE_SIDE_AWARE"]
means=[validation["paired"][x.lower()]["mean2"]/200 for x in labels]
intervals=[[v/200 for v in validation["paired"][x.lower()]["interval95"]] for x in labels]
fig,ax=plt.subplots(figsize=(9,4.8),layout="constrained")
ax.bar(labels,means,color=["#288b87","#4f6999"],width=.55)
ax.errorbar(labels,means,yerr=[[m-a for m,(a,b) in zip(means,intervals)],
                              [b-m for m,(a,b) in zip(means,intervals)]],fmt="none",color="#192b35",capsize=6)
ax.axhline(0,color="#444",linewidth=.8)
ax.set_ylabel("Paired exogenous P&L difference, currency units")
ax.set_title("Validation versus ADAPTIVE_CONTROL")
ax.text(.01,-.24,"30 validation seeds, nine regimes, two market models; seed-block bootstrap 95% CI.\nBoth candidates failed the public execution-contribution gate.",transform=ax.transAxes,fontsize=9)
fig.savefig(out/"validation-paired.png",dpi=180,bbox_inches="tight")
plt.close(fig)
systems=json.loads(Path("results/phase2/continuation/systems/aggregate.json").read_text())
fig,ax=plt.subplots(figsize=(8,4.8),layout="constrained")
for model in ("REFRESH_V1","PERSISTENT_V2"):
    ax.plot([1,5,10],[systems[f"{model}/MIXED/arrivals{x}"]["medianStepsPerSecond"] for x in (1,5,10)],marker="o",label=model)
ax.set_xticks([1,5,10]);ax.set_xlabel("Opposing arrivals per step");ax.set_ylabel("Median simulation steps per second")
ax.set_title("Fixed-duration arrival intensity")
ax.legend();ax.grid(alpha=.2)
ax.text(.01,-.22,"2,000 steps, five seeds per cell, single worker; shared host.",transform=ax.transAxes,fontsize=9)
fig.savefig(out/"arrival-scaling.png",dpi=180,bbox_inches="tight")
