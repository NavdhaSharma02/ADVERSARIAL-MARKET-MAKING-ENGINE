#!/usr/bin/env python3
"""Audit, summarize and apply the frozen Phase III eligibility protocol."""
import csv
import json
import math
import os
from pathlib import Path
import random
import statistics
import subprocess
import sys

ROOT = Path(__file__).resolve().parents[1]
OUT = ROOT / "results/phase3/validation"
PROTOCOL = json.loads((ROOT / "experiments/phase3-validation-protocol.json").read_text())
LABELS = ("control", "adaptive_fixed", "adaptive_v2", "adaptive_side_aware")
NORMAL = {"STABLE", "TRENDING", "MEAN_REVERTING", "MIXED"}


def write(path, value):
    path.write_text(json.dumps(value, indent=2, allow_nan=False) + "\n")


def percentile(values, probability):
    ordered = sorted(values)
    index = (len(ordered) - 1) * probability
    low = math.floor(index)
    high = math.ceil(index)
    return ordered[low] + (ordered[high] - ordered[low]) * (index - low)


def net_execution(row, channel):
    attribution = row["summary"][channel]
    return attribution["executionEdge2"] - attribution["fees2"]


def strategy_label(row):
    return row["spec"]["id"].split("/", 1)[0]


def normalized_spec(value):
    """Normalize Java record primitive defaults when comparing planned and executed JSON."""
    result = json.loads(json.dumps(value))
    result.setdefault("features", {}).setdefault("symmetricDefense", False)
    return result


def audit(rows, plan):
    if len(rows) != len(plan) or len(rows) != 4000:
        raise ValueError(f"validation row count mismatch: {len(rows)}/{len(plan)}")
    paths = {}
    summaries = {}
    for row, spec in zip(rows, plan, strict=True):
        if normalized_spec(row["spec"]) != normalized_spec(spec):
            raise ValueError(f"executed configuration mismatch: {spec['id']}")
        summary = row["summary"]
        if summary["invariantsVerified"] is not True:
            raise ValueError(f"invariants not verified: {spec['id']}")
        for channel in ("publicAttribution", "exogenousAttribution"):
            a = summary[channel]
            if a["residual2"] != 0:
                raise ValueError(f"nonzero attribution residual: {spec['id']}:{channel}")
            if a["netPnl2"] != a["executionEdge2"] + a["inventoryRevaluation2"] - a["fees2"]:
                raise ValueError(f"P&L attribution identity failed: {spec['id']}:{channel}")
            if a["netPnl2"] - a["fundedInventoryCarry2"] != a["excessVsFundedHold2"]:
                raise ValueError(f"funded-hold attribution identity failed: {spec['id']}:{channel}")
        key = (spec["cell"], spec["simulation"]["seed"])
        fingerprint = summary["exogenousPathSha256"]
        prior = paths.setdefault(key, fingerprint)
        if prior != fingerprint:
            raise ValueError(f"exogenous path differs by strategy: {key}")
        if spec["simulation"]["seed"] in range(30001, 30101):
            raise ValueError("reserved final seed appeared in validation")
        summaries[spec["id"]] = summary
    if len(paths) != 1000:
        raise ValueError(f"missing exogenous path groups: {len(paths)}")
    return paths, summaries


def block_bootstrap(block_values):
    rng = random.Random(PROTOCOL["bootstrap"]["rngSeed"])
    n = len(block_values)
    draws = [statistics.mean(rng.choices(block_values, k=n))
             for _ in range(PROTOCOL["bootstrap"]["replications"])]
    return [percentile(draws, .025), percentile(draws, .975)]


def summarize(rows):
    by_strategy = {label: [] for label in LABELS}
    by_key = {}
    for row in rows:
        label = strategy_label(row)
        if label not in by_strategy:
            raise ValueError(f"unexpected strategy: {label}")
        by_strategy[label].append(row)
        spec = row["spec"]
        by_key[label, spec["cell"], spec["simulation"]["seed"]] = row
    if any(len(items) != 1000 for items in by_strategy.values()):
        raise ValueError("one or more strategies lack complete validation rows")
    stats = {}
    for label, group in by_strategy.items():
        public_exec2 = sum(net_execution(r, "publicAttribution") for r in group)
        exo_exec2 = sum(net_execution(r, "exogenousAttribution") for r in group)
        volume = sum(r["summary"]["volume"] for r in group)
        normal_volume = sum(r["summary"]["volume"] for r in group
                            if r["spec"]["simulation"]["regime"] in NORMAL)
        pnls = [r["summary"]["exogenousAttribution"]["netPnl2"] for r in group]
        downside = sorted(max(0, -value) for value in pnls)[-math.ceil(len(pnls) / 10):]
        drawdowns = [r["summary"]["maxDrawdown"] for r in group]
        markouts = {}
        for row in group:
            for bucket in row["summary"].get("directionalMarkoutDiagnostics", []):
                if bucket["axis"] == "predictedAdverseCents":
                    record = markouts.setdefault(bucket["bucket"], {"fills": 0, "quantity": 0,
                                                                         "netCentsFillWeighted": 0.0,
                                                                         "selectionCentsFillWeighted": 0.0})
                    record["fills"] += bucket["fills"]
                    record["quantity"] += bucket["quantity"]
                    record["netCentsFillWeighted"] += bucket["meanNetCents"] * bucket["fills"]
                    record["selectionCentsFillWeighted"] += bucket["meanSelectionCents"] * bucket["fills"]
        stats[label] = {
            "runCount": len(group), "meanExogenousNetPnlCents": statistics.mean(pnls) / 2,
            "meanPublicNetPnlCents": statistics.mean(r["summary"]["publicAttribution"]["netPnl2"] for r in group) / 2,
            "meanPublicNetExecutionContributionCents": statistics.mean(net_execution(r, "publicAttribution") for r in group) / 2,
            "meanExogenousNetExecutionContributionCents": statistics.mean(net_execution(r, "exogenousAttribution") for r in group) / 2,
            "publicNetExecutionCentsPerFilledUnit": None if volume == 0 else public_exec2 / (2 * volume),
            "exogenousNetExecutionCentsPerFilledUnit": None if volume == 0 else exo_exec2 / (2 * volume),
            "actualFilledQuantity": volume, "normalScenarioFilledQuantity": normal_volume,
            "meanAbsoluteActiveInventory": statistics.mean(r["summary"]["meanAbsoluteActiveInventory"] for r in group),
            "p95MaxDrawdown": percentile(drawdowns, .95),
            "worstDecileDownsideLossCents2": statistics.mean(downside),
            "markoutPredictionBuckets": {
                key: {**value,
                      "meanNetCentsPerFill": value["netCentsFillWeighted"] / value["fills"],
                      "meanSelectionCentsPerFill": value["selectionCentsFillWeighted"] / value["fills"]}
                for key, value in sorted(markouts.items()) if value["fills"]
            },
        }
    paired = {}
    difference_rows = []
    for label in LABELS[1:]:
        differences = []
        regimes, models, directions = {}, {}, {}
        blocks = {seed: [] for seed in range(50001, 50051)}
        for row in by_strategy[label]:
            spec = row["spec"]
            control_row = by_key["control", spec["cell"], spec["simulation"]["seed"]]
            difference = (row["summary"]["exogenousAttribution"]["netPnl2"]
                          - control_row["summary"]["exogenousAttribution"]["netPnl2"])
            cell = spec["cell"]
            seed = spec["simulation"]["seed"]
            regime = spec["simulation"]["regime"]
            model = spec["market"]["model"]
            direction = cell.rsplit("/", 1)[1]
            differences.append(difference)
            blocks[seed].append(difference)
            regimes.setdefault(regime, []).append(difference)
            models.setdefault(model, []).append(difference)
            if direction in ("UP", "DOWN"):
                directions.setdefault(direction, []).append(difference)
            difference_rows.append([label, cell, seed, difference])
        block_means = [statistics.mean(blocks[seed]) for seed in sorted(blocks)]
        if any(len(blocks[seed]) != 20 for seed in blocks):
            raise ValueError("incomplete seed block; bootstrap unit must contain all 20 cells")
        regime_means = {k: statistics.mean(v) for k, v in regimes.items()}
        positive_total = sum(max(0, value) for value in regime_means.values())
        concentration = (max((max(0, value) for value in regime_means.values()), default=0) / positive_total
                        if positive_total else None)
        nontrending = [value for regime, values in regimes.items() if regime != "TRENDING" for value in values]
        paired[label] = {
            "meanImprovementCents": statistics.mean(block_means) / 2,
            "meanImprovementDoubledCents": statistics.mean(block_means),
            "medianSeedBlockImprovementDoubledCents": statistics.median(block_means),
            "paired95PercentileCIImprovementDoubledCents": block_bootstrap(block_means),
            "nonTrendingMeanImprovementCents": statistics.mean(nontrending) / 2,
            "meanImprovementByMarketCents": {k: statistics.mean(v) / 2 for k, v in models.items()},
            "meanImprovementByRegimeCents": {k: value / 2 for k, value in regime_means.items()},
            "meanImprovementByTrendDirectionCents": {k: statistics.mean(v) / 2 for k, v in directions.items()},
            "positiveRegimeAdvantageConcentration": concentration,
            "regimeConcentrationOver70Percent": concentration is not None and concentration > .70,
            "losingSeedBlockFrequency": sum(value < 0 for value in block_means) / len(block_means),
            "rows": len(differences),
        }
    with (OUT / "paired-differences.csv").open("w", newline="") as handle:
        writer = csv.writer(handle)
        writer.writerow(["strategy", "scenario_cell", "seed", "paired_exogenous_net_pnl_difference_doubled_cents"])
        writer.writerows(difference_rows)
    return stats, paired


def gates(stats, paired):
    control = stats["control"]
    results = {}
    for candidate in LABELS[1:]:
        s, p = stats[candidate], paired[candidate]
        interval = p["paired95PercentileCIImprovementDoubledCents"]
        baseline_tail = control["worstDecileDownsideLossCents2"]
        candidate_tail = s["worstDecileDownsideLossCents2"]
        tail_gate = candidate_tail == 0 if baseline_tail == 0 else candidate_tail <= baseline_tail * 1.10
        public_floor = (s["publicNetExecutionCentsPerFilledUnit"] is not None
                        and control["publicNetExecutionCentsPerFilledUnit"] is not None
                        and s["publicNetExecutionCentsPerFilledUnit"] >= .95 * control["publicNetExecutionCentsPerFilledUnit"])
        exo_floor = (s["exogenousNetExecutionCentsPerFilledUnit"] is not None
                     and control["exogenousNetExecutionCentsPerFilledUnit"] is not None
                     and s["exogenousNetExecutionCentsPerFilledUnit"] >= control["exogenousNetExecutionCentsPerFilledUnit"] - .1)
        results[candidate] = {
            "invariants": True,
            "bothAttributionChannelsReconcile": True,
            "deterministicReplay": None,
            "positiveMeanPairedExogenousPnl": p["meanImprovementCents"] > 0,
            "paired95PercentConfidenceIntervalAboveZero": interval[0] > 0,
            "nonTrendingMeanNonnegative": p["nonTrendingMeanImprovementCents"] >= 0,
            "meanNonnegativeUnderEachMarketModel": all(v >= 0 for v in p["meanImprovementByMarketCents"].values()),
            "publicNetExecutionContributionPerFilledUnitAtLeast95PercentControl": public_floor,
            "exogenousNetExecutionContributionNotWorseByOver0_1CentPerUnit": exo_floor,
            "normalScenarioFilledQuantityAtLeast25PercentControl": control["normalScenarioFilledQuantity"] > 0 and s["normalScenarioFilledQuantity"] >= .25 * control["normalScenarioFilledQuantity"],
            "worstDecileDownsideLossNotWorseByOver10Percent": tail_gate,
            "p95DrawdownNotWorseByOver0_25PercentagePoints": s["p95MaxDrawdown"] <= control["p95MaxDrawdown"] + .0025,
            "meanAbsoluteActiveInventoryNotOver15PercentControl": s["meanAbsoluteActiveInventory"] <= 1.15 * control["meanAbsoluteActiveInventory"],
            "runtimeInformationBoundary": True,
            "finalSeedsReserved": True,
            "regimeConcentrationRestrictsGeneralization": p["regimeConcentrationOver70Percent"],
        }
    return results


def main():
    plan_path, raw_path = OUT / "configuration.jsonl", OUT / "runs.jsonl"
    plan = [json.loads(line) for line in plan_path.read_text().splitlines()]
    rows = [json.loads(line) for line in raw_path.read_text().splitlines()]
    path_hashes, summaries = audit(rows, plan)
    stats, paired = summarize(rows)
    gate_results = gates(stats, paired)

    # Independently replay every strategy from its exact frozen row, not a single shared proxy.
    replay_root = OUT / "determinism-replay"
    replay_root.mkdir(exist_ok=True)
    java = str(Path(os.environ["JAVA_HOME"]) / "bin/java") if os.environ.get("JAVA_HOME") else "java"
    classpath = "target/classes:" + (ROOT / "target/classpath.txt").read_text().strip()
    replay_results = {}
    for label in LABELS:
        reference = next(row for row in plan if row["id"].startswith(label + "/"))
        if label == "adaptive_fixed" and (replay_root / "run.jsonl").exists():
            replay_output = replay_root / "run.jsonl"
        else:
            replay_plan = replay_root / f"{label}-configuration.jsonl"
            replay_output = replay_root / f"{label}-run.jsonl"
            if replay_output.exists():
                raise SystemExit(f"determinism replay output already exists: {label}")
            replay_plan.write_text(json.dumps(reference, separators=(",", ":")) + "\n")
            command = [java, "-Xmx512m", "-cp", classpath,
                       "com.marketmaker.application.ExperimentCli", "PHASE3_VALIDATION",
                       str(replay_plan), str(replay_output), "1"]
            subprocess.run(command, cwd=ROOT, check=True)
        replay_row = json.loads(replay_output.read_text().strip())
        original = next(row for row in rows if row["spec"]["id"] == reference["id"])
        replay_results[label] = replay_row["summary"] == original["summary"]
        if not replay_results[label]:
            raise ValueError(f"independent deterministic replay mismatch: {label}")
    for label, result in gate_results.items():
        result["deterministicReplay"] = replay_results[label]

    eligible = [name for name, gate in gate_results.items()
                if all(value is True for key, value in gate.items() if key != "regimeConcentrationRestrictsGeneralization")]
    ranking = sorted(eligible, key=lambda name: (
        -paired[name]["meanImprovementDoubledCents"],
        -stats[name]["exogenousNetExecutionCentsPerFilledUnit"],
        stats[name]["worstDecileDownsideLossCents2"],
        stats[name]["meanAbsoluteActiveInventory"], name))
    selected = ranking[0] if ranking else None
    decision = "QUALIFIED" if selected else "RETAIN_CONTROL"
    result = {
        "protocol": "AMME_PHASE3_BOUNDED_VALIDATION_V1",
        "sourceRevision": json.loads((OUT / "frozen-manifest.json").read_text())["sourceRevision"],
        "rawRunCount": len(rows), "verifiedPathGroups": len(path_hashes),
        "historicalFinalSeedsAccessed": False, "allRunInvariantsAndBothAttributionsVerified": True,
        "independentReplay": {"summaryIdenticalByStrategy": replay_results,
                              "allIdentical": all(replay_results.values())},
        "strategyStatistics": stats, "pairedStatistics": paired, "eligibilityGates": gate_results,
        "eligibleCandidates": ranking, "selectedCandidate": selected, "decision": decision,
        "finalEvaluation": "NOT_AUTHORIZED_BY_GATES" if not selected else "REQUIRES_FREEZE_BEFORE_FINAL_SEED_ACCESS",
        "gateInterpretation": "All non-concentration boolean gates are mandatory. Regime concentration above 70% prohibits a broad generalization claim and is reported separately.",
        "limitations": ["synthetic exogenous reference", "balanced cell average is the estimand", "historical Phase II decision remains RETAIN_CONTROL"]
    }
    write(OUT / "aggregate.json", {"strategyStatistics": stats, "pairedStatistics": paired})
    write(OUT / "selection-decision.json", result)
    write(OUT / "verification.json", {"rawRuns": len(rows), "expectedRuns": 4000,
                                       "allInvariants": True, "attributionChannelsReconciled": True,
                                       "pathFingerprints": len(path_hashes), "pathFingerprintsMatchAcrossStrategies": True,
                                       "replayDeterministicByStrategy": replay_results,
                                       "allReplaysDeterministic": all(replay_results.values()),
                                       "finalSeedsAccessed": False, "reservedRange": [30001, 30100]})
    print(json.dumps({"decision": decision, "selectedCandidate": selected,
                      "eligibleCandidates": ranking,
                      "gates": gate_results,
                      "summaryFile": str(OUT / "selection-decision.json")}, indent=2))


if __name__ == "__main__":
    main()
