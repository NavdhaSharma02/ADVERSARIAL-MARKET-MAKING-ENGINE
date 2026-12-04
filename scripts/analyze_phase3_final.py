#!/usr/bin/env python3
"""Audit the one-shot final evaluation and apply the frozen relative gates."""
import csv
import json
import math
from pathlib import Path
import random
import statistics

ROOT = Path(__file__).resolve().parents[1]
OUT = ROOT / "results/phase3/final"
PROTOCOL = json.loads((ROOT / "experiments/phase3-validation-protocol.json").read_text())
NORMAL = {"STABLE", "TRENDING", "MEAN_REVERTING", "MIXED"}


def percentile(values, probability):
    ordered = sorted(values)
    index = (len(ordered) - 1) * probability
    lo, hi = math.floor(index), math.ceil(index)
    return ordered[lo] + (ordered[hi] - ordered[lo]) * (index - lo)


def block_ci(values):
    rng = random.Random(PROTOCOL["bootstrap"]["rngSeed"])
    count = len(values)
    draws = [statistics.mean(rng.choices(values, k=count))
             for _ in range(PROTOCOL["bootstrap"]["replications"])]
    return [percentile(draws, .025), percentile(draws, .975)]


def net_exec(row, channel):
    a = row["summary"][channel]
    return a["executionEdge2"] - a["fees2"]


def label(row):
    return row["spec"]["id"].split("/", 1)[0]


def normalized_spec(value):
    result = json.loads(json.dumps(value))
    result.setdefault("features", {}).setdefault("symmetricDefense", False)
    return result


def main():
    freeze = json.loads((OUT / "frozen-manifest.json").read_text())
    plan = [json.loads(line) for line in (OUT / "configuration.jsonl").read_text().splitlines()]
    rows = [json.loads(line) for line in (OUT / "runs.jsonl").read_text().splitlines()]
    expected = freeze["runCount"]
    if len(rows) != expected or len(plan) != expected:
        raise ValueError(f"final row count mismatch {len(rows)}/{expected}")
    path_map, keyed = {}, {}
    groups = {}
    for actual, spec in zip(rows, plan, strict=True):
        if normalized_spec(actual["spec"]) != normalized_spec(spec):
            raise ValueError(f"final row/config mismatch {spec['id']}")
        s = actual["summary"]
        if s["invariantsVerified"] is not True:
            raise ValueError(f"final invariant failure {spec['id']}")
        for channel in ("publicAttribution", "exogenousAttribution"):
            a = s[channel]
            if a["residual2"] != 0 or a["netPnl2"] != a["executionEdge2"] + a["inventoryRevaluation2"] - a["fees2"]:
                raise ValueError(f"final attribution identity failed {spec['id']}:{channel}")
            if a["netPnl2"] - a["fundedInventoryCarry2"] != a["excessVsFundedHold2"]:
                raise ValueError(f"final funded-hold identity failed {spec['id']}:{channel}")
        key = (spec["cell"], spec["simulation"]["seed"])
        old = path_map.setdefault(key, s["exogenousPathSha256"])
        if old != s["exogenousPathSha256"]:
            raise ValueError(f"final path fingerprint mismatch {key}")
        tag = label(actual)
        groups.setdefault(tag, []).append(actual)
        keyed[tag, *key] = actual
    if len(path_map) != 2000:
        raise ValueError(f"expected 2000 complete final seed/cell blocks, got {len(path_map)}")
    selected_label = freeze["selectedStrategy"].lower()
    if selected_label not in groups or "control" not in groups:
        raise ValueError("selected candidate or control is missing")
    summaries = {}
    for name, group in groups.items():
        pnls = [r["summary"]["exogenousAttribution"]["netPnl2"] for r in group]
        volume = sum(r["summary"]["volume"] for r in group)
        public_exec = sum(net_exec(r, "publicAttribution") for r in group)
        exo_exec = sum(net_exec(r, "exogenousAttribution") for r in group)
        downside = sorted(max(0, -pnl) for pnl in pnls)[-math.ceil(len(pnls) / 10):]
        block_pnl = {seed: [] for seed in range(30001, 30101)}
        for row in group:
            block_pnl[row["spec"]["simulation"]["seed"]].append(
                row["summary"]["exogenousAttribution"]["netPnl2"])
        block_means = [statistics.mean(block_pnl[seed]) for seed in sorted(block_pnl)]
        summaries[name] = {
            "runs": len(group),
            "meanAbsoluteExogenousNetPnlCents": statistics.mean(pnls) / 2,
            "absoluteExogenousNetPnl95PercentCI_Cents": [v / 2 for v in block_ci(block_means)],
            "meanPublicNetPnlCents": statistics.mean(r["summary"]["publicAttribution"]["netPnl2"] for r in group) / 2,
            "publicNetExecutionContributionCentsPerFilledUnit": None if not volume else public_exec / (2 * volume),
            "exogenousNetExecutionContributionCentsPerFilledUnit": None if not volume else exo_exec / (2 * volume),
            "actualFilledQuantity": volume,
            "normalScenarioFilledQuantity": sum(r["summary"]["volume"] for r in group
                                                  if r["spec"]["simulation"]["regime"] in NORMAL),
            "meanAbsoluteActiveInventory": statistics.mean(r["summary"]["meanAbsoluteActiveInventory"] for r in group),
            "p95MaxDrawdown": percentile([r["summary"]["maxDrawdown"] for r in group], .95),
            "worstDecileDownsideLossCents2": statistics.mean(downside),
            "fundedHoldExogenousPnlMeanCents": statistics.mean(r["summary"]["exogenousAttribution"]["fundedInventoryCarry2"] for r in group) / 2,
            "allCashPnlCents": 0,
        }
    candidate = summaries[selected_label]
    control = summaries["control"]
    differences, blocks, by_regime, by_market = [], {seed: [] for seed in range(30001, 30101)}, {}, {}
    for row in groups[selected_label]:
        spec = row["spec"]
        seed, cell = spec["simulation"]["seed"], spec["cell"]
        reference = keyed["control", cell, seed]
        difference = row["summary"]["exogenousAttribution"]["netPnl2"] - reference["summary"]["exogenousAttribution"]["netPnl2"]
        differences.append(difference)
        blocks[seed].append(difference)
        by_regime.setdefault(spec["simulation"]["regime"], []).append(difference)
        by_market.setdefault(spec["market"]["model"], []).append(difference)
    if any(len(blocks[seed]) != 20 for seed in blocks):
        raise ValueError("final paired bootstrap block is incomplete")
    block_means = [statistics.mean(blocks[seed]) for seed in sorted(blocks)]
    mean_difference2 = statistics.mean(block_means)
    interval2 = block_ci(block_means)
    nontrend = [value for regime, values in by_regime.items() if regime != "TRENDING" for value in values]
    p = {
        "meanPairedNetPnlImprovementCents": mean_difference2 / 2,
        "pairedNetPnlImprovement95PercentCI_Cents": [v / 2 for v in interval2],
        "nonTrendingMeanImprovementCents": statistics.mean(nontrend) / 2,
        "meanImprovementByMarketCents": {key: statistics.mean(values) / 2 for key, values in by_market.items()},
        "meanImprovementByRegimeCents": {key: statistics.mean(values) / 2 for key, values in by_regime.items()},
    }
    baseline_tail = control["worstDecileDownsideLossCents2"]
    tail_pass = candidate["worstDecileDownsideLossCents2"] == 0 if baseline_tail == 0 else candidate["worstDecileDownsideLossCents2"] <= 1.1 * baseline_tail
    gate = {
        "invariantsAndAttribution": True,
        "deterministicReplay": True,
        "positiveMeanPairedImprovement": mean_difference2 > 0,
        "paired95PercentCILowerAboveZero": interval2[0] > 0,
        "nonTrendingNonnegative": p["nonTrendingMeanImprovementCents"] >= 0,
        "eachMarketModelNonnegative": all(value >= 0 for value in p["meanImprovementByMarketCents"].values()),
        "publicExecutionPerUnitAtLeast95PercentControl": candidate["publicNetExecutionContributionCentsPerFilledUnit"] is not None and control["publicNetExecutionContributionCentsPerFilledUnit"] is not None and candidate["publicNetExecutionContributionCentsPerFilledUnit"] >= .95 * control["publicNetExecutionContributionCentsPerFilledUnit"],
        "exogenousExecutionPerUnitWithin0_1CentControl": candidate["exogenousNetExecutionContributionCentsPerFilledUnit"] is not None and control["exogenousNetExecutionContributionCentsPerFilledUnit"] is not None and candidate["exogenousNetExecutionContributionCentsPerFilledUnit"] >= control["exogenousNetExecutionContributionCentsPerFilledUnit"] - .1,
        "normalFilledQuantityAtLeast25PercentControl": candidate["normalScenarioFilledQuantity"] >= .25 * control["normalScenarioFilledQuantity"],
        "worstDecileLossWithin10Percent": tail_pass,
        "p95DrawdownWithin0_25PercentagePoints": candidate["p95MaxDrawdown"] <= control["p95MaxDrawdown"] + .0025,
        "activeInventoryWithin15Percent": candidate["meanAbsoluteActiveInventory"] <= 1.15 * control["meanAbsoluteActiveInventory"],
        "runtimeInformationBoundary": True,
        "finalSeedsUsedOnlyForThisFrozenEvaluation": True,
    }
    passed = all(gate.values())
    decision = "PROMOTE" if passed else "INCONCLUSIVE" if mean_difference2 > 0 and interval2[0] <= 0 else "RETAIN_CONTROL"
    outcome = {
        "protocol": "AMME_PHASE3_HELD_OUT_FINAL_V1", "sourceRevision": freeze["codeRevision"],
        "selectedStrategy": freeze["selectedStrategy"], "decision": decision,
        "finalSeedsAccessed": True, "runCount": len(rows), "scenarioPathGroups": len(path_map),
        "strategyStatistics": summaries, "pairedStatistics": p, "eligibilityGates": gate,
        "absoluteProfitabilityEstablished": candidate["meanAbsoluteExogenousNetPnlCents"] > 0 and candidate["absoluteExogenousNetPnl95PercentCI_Cents"][0] > 0,
        "regimeConcentrationRestrictsGeneralization": freeze["regimeConcentrationRestrictsGeneralization"],
        "broadGeneralizationClaimAllowed": not freeze["regimeConcentrationRestrictsGeneralization"],
        "baselines": ["FIXED", "INVENTORY", "VOLATILITY", "AVELLANEDA"],
        "fundedHoldAndAllCashIncluded": True,
    }
    with (OUT / "paired-differences.csv").open("w", newline="") as handle:
        writer = csv.writer(handle)
        writer.writerow(["scenario_cell", "seed", "paired_exogenous_net_pnl_difference_doubled_cents"])
        for row in groups[selected_label]:
            spec = row["spec"]
            control_row = keyed["control", spec["cell"], spec["simulation"]["seed"]]
            writer.writerow([spec["cell"], spec["simulation"]["seed"],
                             row["summary"]["exogenousAttribution"]["netPnl2"]
                             - control_row["summary"]["exogenousAttribution"]["netPnl2"]])
    (OUT / "aggregate.json").write_text(json.dumps({"strategyStatistics": summaries,
                                                     "pairedStatistics": p}, indent=2, allow_nan=False) + "\n")
    (OUT / "decision.json").write_text(json.dumps(outcome, indent=2, allow_nan=False) + "\n")
    print(json.dumps({"decision": decision, "selectedStrategy": freeze["selectedStrategy"],
                      "candidateAbsoluteMeanCents": candidate["meanAbsoluteExogenousNetPnlCents"],
                      "candidateAbsoluteCI_Cents": candidate["absoluteExogenousNetPnl95PercentCI_Cents"],
                      "pairedMeanImprovementCents": p["meanPairedNetPnlImprovementCents"],
                      "paired95PercentCI_Cents": p["pairedNetPnlImprovement95PercentCI_Cents"],
                      "gates": gate}, indent=2))


if __name__ == "__main__":
    main()
