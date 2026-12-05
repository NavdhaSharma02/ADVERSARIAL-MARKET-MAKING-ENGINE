#!/usr/bin/env python3
"""Render charts from saved evidence into a local output directory by default."""
import argparse,json,csv,statistics
from pathlib import Path
import matplotlib
matplotlib.use("Agg")
import matplotlib.pyplot as plt
import numpy as np
parser=argparse.ArgumentParser()
parser.add_argument("--input",default="results/benchmark.json")
parser.add_argument("--output-dir",default="runs/charts")
args=parser.parse_args()
root=Path(args.output_dir);root.mkdir(parents=True,exist_ok=True)
data=json.loads(Path(args.input).read_text())
rows=[r for r in data["rows"] if r["group"]=="out-of-sample"]
strategies=["FIXED","INVENTORY","VOLATILITY","AVELLANEDA","ADAPTIVE"]
regimes=["STABLE","TRENDING","MEAN_REVERTING","HIGH_VOLATILITY","LOW_LIQUIDITY","SHOCK","TOXIC","AGGRESSIVE","MIXED"]
plt.rcParams.update({"figure.facecolor":"#101419","axes.facecolor":"#101419","text.color":"#e0e5ed","axes.labelcolor":"#c8d0da","xtick.color":"#c8d0da","ytick.color":"#c8d0da","axes.edgecolor":"#4a515c","font.size":10,"savefig.facecolor":"#101419"})
means=[];sds=[]
with (root/"strategy-summary.csv").open("w") as f:
 writer=csv.writer(f);writer.writerow(["strategy","n","mean_net_pnl_cents","sample_sd_cents","min_pnl_cents","max_pnl_cents","mean_excess_over_buyhold_cents"])
 for strategy in strategies:
  selected=[r for r in rows if r["config"]["strategy"]==strategy];values=[r["summary"]["pnl"] for r in selected]
  means.append(statistics.mean(values)/100);sds.append(statistics.stdev(values)/100)
  writer.writerow([strategy,len(values),statistics.mean(values),statistics.stdev(values),min(values),max(values),statistics.mean(r["summary"]["excessPnlOverBuyAndHold"] for r in selected)])
fig,ax=plt.subplots(figsize=(10,5));ax.bar(strategies,means,yerr=sds,color=["#748494"]*4+["#e3b460"],capsize=4);ax.axhline(0,color="#aaa",lw=.8);ax.set_ylabel("Net P&L · currency units");ax.set_title("Synthetic outcomes · 9 regimes × 5 seeds per strategy\nBars: mean; whiskers: sample SD across different regimes and seeds");fig.tight_layout();fig.savefig(root/"strategy-comparison.png",dpi=150);plt.close(fig)
values=np.array([[statistics.mean(r["summary"]["pnl"] for r in rows if r["config"]["regime"]==regime and r["config"]["strategy"]==strategy)/100 for strategy in strategies] for regime in regimes])
fig,ax=plt.subplots(figsize=(10,7));lim=max(abs(values.min()),abs(values.max()),1);im=ax.imshow(values,cmap="RdYlGn",vmin=-lim,vmax=lim,aspect="auto");ax.set_xticks(range(5),strategies);ax.set_yticks(range(9),regimes)
for i in range(9):
 for j in range(5):ax.text(j,i,f"{values[i,j]:+.1f}",ha="center",va="center",color="black",fontsize=9)
ax.set_title("Mean net P&L after fees · synthetic currency units\nFive independent evaluation seeds per cell; no tournament or real-market claim");fig.colorbar(im,ax=ax,label="Net P&L");fig.tight_layout();fig.savefig(root/"regime-heatmap.png",dpi=150);plt.close(fig)
fig,axs=plt.subplots(1,2,figsize=(10,4));scale=data["scale"]
for ax,key,label in [(axs[0],"stepsPerSecond","Simulation steps / second"),(axs[1],"heapUsedAfterBytes","Observed heap after run · MiB")]:
 groups=[[r[key]/(1024**2 if key=="heapUsedAfterBytes" else 1) for r in scale if r["config"]["steps"]==n] for n in [2000,20000]]
 ax.boxplot(groups,tick_labels=["2,000 steps","20,000 steps"]);ax.set_ylabel(label)
fig.suptitle("10× run length · three seeds per scale · shared host, 512 MiB heap\nAfter-run heap includes retained IDs and GC timing; not a peak measurement",fontsize=10);fig.tight_layout();fig.savefig(root/"scale.png",dpi=150);plt.close(fig)
print("Generated strategy-comparison.png, regime-heatmap.png, scale.png and strategy-summary.csv from actual benchmark.json")
