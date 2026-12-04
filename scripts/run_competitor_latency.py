#!/usr/bin/env python3
"""Measure competing-maker delay sensitivity on the fixed Phase II stress split."""
import argparse
import os
from pathlib import Path
import subprocess
from run_phase2 import LEGACY, CANDIDATES, aggregate, execute, specs, tuning

parser = argparse.ArgumentParser()
parser.add_argument("--output", type=Path, default=Path("results/phase2/completion"))
parser.add_argument("--revision", required=True)
parser.add_argument("--workers", type=int, default=3)
args = parser.parse_args()
args.output = args.output.resolve()
args.output.mkdir(parents=True, exist_ok=True)
args.java = str(Path(os.environ["JAVA_HOME"]) / "bin/java") if os.environ.get("JAVA_HOME") else "java"
args.classpath = "target/classes:" + Path("target/classpath.txt").read_text().strip()
policies = {"control": tuning(LEGACY), **{name.lower(): tuning(name) for name in CANDIDATES}}
cells = [(f"{model}/MIXED/competitor-delay-{delay}", model, "MIXED", {},
          {"competitorPlacementLatency": delay, "competitorCancellationLatency": delay},
          {"COMPETING_MARKET_MAKER": 1})
         for model in ("REFRESH_V1", "PERSISTENT_V2") for delay in (0, 2, 10)]
plan = list(specs(args.revision, "stress", policies, cells))
rows = execute(args, "competitor-latency", "stress", plan)
aggregate(rows, args.output / "competitor-latency", True)
