#!/usr/bin/env python3
"""Run the predefined Phase II matrices through Java, preserving plans and raw evidence."""
import argparse
import copy
import csv
import hashlib
import itertools
import json
import math
import os
from pathlib import Path
import random
import statistics as stats
import subprocess
import time

ROOT = Path(__file__).resolve().parents[1]
PROTOCOL = json.loads((ROOT / "experiments/phase2-seeds.json").read_text())
LEGACY = "ADAPTIVE_CONTROL"
CANDIDATES = ("ADAPTIVE_V2", "ADAPTIVE_SIDE_AWARE")
NORMAL = {"STABLE", "MEAN_REVERTING", "TRENDING", "MIXED"}
OUTCOMES = ("publicAttribution", "exogenousAttribution")


def canonical(value):
    return json.dumps(value, sort_keys=True, separators=(",", ":"), allow_nan=False)


def write(path, value):
    path.write_text(json.dumps(value, indent=2, allow_nan=False) + "\n")


def digest(path):
    return hashlib.sha256(path.read_bytes()).hexdigest()


def tuning(strategy):
    legacy = strategy not in CANDIDATES
    return {
        "strategy": strategy,
        "features": dict(inventorySkew=True, volatilitySpread=True, toxicityDefense=True,
                         trendAdjustment=legacy, weightedTouch=True, directionalDefense=True,
                         toxicitySizing=True, empiricalAdverseSelection=strategy == CANDIDATES[1], symmetricDefense=False,
                         preserveQueue=not legacy, maximumRetainedQuoteAge=15),
        "parameters": dict(riskAversion=.05, arrivalDecay=.5, baseSize=5, fixedHalfSpread=3),
        "adaptiveV2": dict(betaW=.5, betaU=0, inventoryCoefficient=.12, volatilityCoefficient=1,
                           latencyCoefficient=.2, defenseCoefficient=8, minHalfSpread=2,
                           maxHalfSpread=100, baseQuantity=5),
        "adverseThresholds": dict(halveTicks=2, oneUnitTicks=4),
    }


def variant(policy, **changes):
    result = copy.deepcopy(policy)
    for key, value in changes.items():
        group, field = key.split("__")
        result[group][field] = value
    return result


def cells(regimes):
    return [(f"{model}/{regime}", model, regime, {}, {}, {})
            for model, regime in itertools.product(PROTOCOL["marketModels"], regimes)]


def stress_cells():
    result = []
    for model in PROTOCOL["marketModels"]:
        for name, value in [("baseline", None), ("feeBps", 0), ("feeBps", 5), ("feeBps", 10),
                            ("latencySteps", 0), ("latencySteps", 10), ("liquidity", 5),
                            ("liquidity", 15), ("volatility", .5), ("volatility", 6)]:
            result.append((f"{model}/MIXED/{name}={value}", model, "MIXED",
                           {} if value is None else {name: value}, {}, {}))
        result.extend([
            (f"{model}/MIXED/combined-a", model, "MIXED",
             dict(feeBps=10, latencySteps=10, liquidity=5), {}, {}),
            (f"{model}/MIXED/combined-b", model, "MIXED", dict(volatility=6, liquidity=5), {},
             {"INFORMED": .5, "SWEEPER": .25, "QUOTE_STUFFER": .25}),
        ])
        opponents = ("NOISE", "INFORMED", "MOMENTUM", "CONTRARIAN", "SWEEPER",
                     "COMPETING_MARKET_MAKER", "REGIME_SWITCHER", "SPOOFER", "QUOTE_STUFFER")
        for opponent in opponents:
            result.append((f"{model}/MIXED/{opponent}", model, "MIXED", {}, {}, {opponent: 1}))
        result.append((f"{model}/MIXED/equal-mixture", model, "MIXED", {}, {},
                       {opponent: 1 for opponent in opponents}))
    for direction in (-1, 1):
        result.append((f"PERSISTENT_V2/TRENDING/{direction}", "PERSISTENT_V2", "TRENDING", {},
                       {"trendDirection": direction}, {}))
    result.append(("PERSISTENT_V2/MIXED/ttl50", "PERSISTENT_V2", "MIXED", {}, {"externalTtl": 50}, {}))
    return result


def specs(revision, stage, policies, scenario_cells, seeds=None, steps=2000):
    if seeds is None:
        first, last = PROTOCOL[stage]
        seeds = range(first, last + 1)
    for cell, model, regime, simulation_overrides, market_overrides, weights in scenario_cells:
        for seed in seeds:
            for label, policy in policies.items():
                simulation = dict(seed=seed, steps=steps, strategy=policy["strategy"], regime=regime,
                                  latencySteps=2, feeBps=1, volatility=2, liquidity=30,
                                  defenseEnabled=True)
                simulation.update(simulation_overrides)
                market = dict(model=model, cancellationProbability=.10, externalTtl=30,
                              repricingTicks=8, arrivalsPerStep=1, trendDirection=None,
                              competitorPlacementLatency=None, competitorCancellationLatency=None)
                market.update(market_overrides)
                yield dict(id=f"{label}/{cell}/{seed}", cell=cell, revision=revision,
                           simulation=simulation, opponents=dict(weights=weights, quantityMultiplier=1),
                           features=policy["features"], parameters=policy["parameters"],
                           market=market, adaptiveV2=policy["adaptiveV2"],
                           adverseThresholds=policy["adverseThresholds"])


def policy_id(row):
    return row["spec"]["id"].split("/", 1)[0]


def metric(row, name, channel="exogenousAttribution"):
    a = row["summary"][channel]
    if name == "netExecution2":
        return a["executionEdge2"] - a["fees2"]
    return a[name]


def read_rows(path):
    with path.open() as handle:
        return [json.loads(line) for line in handle]


def verify(rows, plan):
    if len(rows) != len(plan):
        raise ValueError(f"incomplete benchmark: {len(rows)}/{len(plan)}")
    fingerprints = {}
    for row, required in zip(rows, plan, strict=True):
        if row["spec"] != required:
            raise ValueError(f"execution differs from plan: {required['id']}")
        summary = row["summary"]
        if summary["invariantsVerified"] is not True:
            raise ValueError(f"failed invariant: {required['id']}")
        for channel in OUTCOMES:
            a = summary[channel]
            if (a["residual2"] or a["netPnl2"] != a["executionEdge2"] + a["inventoryRevaluation2"] - a["fees2"]
                    or a["netPnl2"] - a["fundedInventoryCarry2"] != a["excessVsFundedHold2"]):
                raise ValueError(f"failed attribution: {required['id']}:{channel}")
        key = required["cell"], required["simulation"]["seed"]
        value = summary["exogenousPathSha256"]
        if fingerprints.setdefault(key, value) != value:
            raise ValueError(f"exogenous path divergence: {key}")
        for side in summary["economicMarkouts"]:
            if side["matured"] < 0 or any(n < 0 for n in side["censored"].values()):
                raise ValueError(f"invalid markout counts: {required['id']}")


def execute(args, tag, stage, plan):
    path = args.output / tag
    path.mkdir(parents=True, exist_ok=True)
    config, raw = path / "configuration.jsonl", path / "runs.jsonl"
    if raw.exists():
        if config.read_text() != "".join(canonical(row) + "\n" for row in plan):
            raise ValueError(f"existing plan mismatch: {path}")
    else:
        config.write_text("".join(canonical(row) + "\n" for row in plan))
        write(path / "configuration.json", dict(plan=config.name, runs=len(plan), stage=stage,
                                                protocol=PROTOCOL, sourceRevision=args.revision))
        manifest = dict(stage=stage, sourceRevision=args.revision, runs=len(plan),
                        planSha256=digest(config), workers=args.workers)
        write(path / "manifest.json", manifest)
        command = [args.java, "-Xmx720m", "-cp", args.classpath,
                   "com.marketmaker.application.ExperimentCli", stage.upper(),
                   str(config), str(raw), str(args.workers)]
        start = time.monotonic()
        if stage == "final":
            command.append(str(args.output / "frozen-candidate-manifest.json"))
        result = subprocess.run(command, cwd=ROOT, check=False)
        manifest.update(command=command, elapsedSeconds=time.monotonic() - start, exitCode=result.returncode)
        if raw.exists():
            manifest["rawSha256"] = digest(raw)
        write(path / "manifest.json", manifest)
        result.check_returncode()
    rows = read_rows(raw)
    verify(rows, plan)
    return rows


def grouped(rows):
    labels = {}
    for row in rows:
        labels.setdefault(policy_id(row), []).append(row)
    return labels


def percentile(values, p):
    ordered = sorted(values)
    index = (len(ordered) - 1) * p
    lower = int(index)
    return ordered[lower] + (ordered[math.ceil(index)] - ordered[lower]) * (index - lower)


def group_stats(rows):
    totals = [metric(row, "netPnl2") for row in rows]
    drawdown = [r["summary"]["maxDrawdown"] for r in rows]
    net_exec = stats.mean(metric(r, "netExecution2") for r in rows)
    return dict(runs=len(rows), meanExogenousPnl2=stats.mean(totals),
                meanPublicPnl2=stats.mean(metric(r, "netPnl2", "publicAttribution") for r in rows),
                meanNetExecution2=net_exec,
                meanPublicNetExecution2=stats.mean(metric(r, "netExecution2", "publicAttribution") for r in rows),
                meanActiveInventory=stats.mean(r["summary"]["meanAbsoluteActiveInventory"] for r in rows),
                p95Drawdown=percentile(drawdown, .95),
                worstDecilePnl2=stats.mean(sorted(totals)[:math.ceil(len(rows) / 10)]),
                filledVolume=sum(r["summary"]["volume"] for r in rows
                                 if r["spec"]["simulation"]["regime"] in NORMAL))


def paired(rows, out):
    groups = grouped(rows)
    controls = {(r["spec"]["cell"], r["spec"]["simulation"]["seed"]): r
                for r in groups["control"]}
    result = {}
    with (out / "paired-differences.csv").open("w", newline="") as file:
        writer = csv.writer(file)
        writer.writerow(["policy", "cell", "seed", "differenceDoubledCents"])
        for label, group in groups.items():
            if label == "control":
                continue
            blocks, regimes, markets, diffs = {}, {}, {}, []
            for row in group:
                spec = row["spec"]
                cell, seed = spec["cell"], spec["simulation"]["seed"]
                difference = metric(row, "netPnl2") - metric(controls[cell, seed], "netPnl2")
                writer.writerow([label, cell, seed, difference])
                diffs.append(difference)
                blocks.setdefault(seed, []).append(difference)
                regimes.setdefault(spec["simulation"]["regime"], []).append(difference)
                markets.setdefault(spec["market"]["model"], []).append(difference)
            if len({len(block) for block in blocks.values()}) != 1:
                raise ValueError("unequal seed blocks")
            block_means = [stats.mean(blocks[seed]) for seed in sorted(blocks)]
            rng = random.Random(PROTOCOL["bootstrapRng"])
            draws = [stats.mean(rng.choices(block_means, k=len(block_means))) for _ in range(
                PROTOCOL["bootstrapReplications"])]
            nontrend = [d for name, values in regimes.items() if name != "TRENDING" for d in values]
            result[label] = dict(mean2=stats.mean(block_means), median2=stats.median(block_means),
                                 interval95=[percentile(draws, .025), percentile(draws, .975)],
                                 losingSeedFrequency=sum(x < 0 for x in block_means) / len(block_means),
                                 losingRunFrequency=sum(x < 0 for x in diffs) / len(diffs),
                                 nonTrendingMean2=stats.mean(nontrend) if nontrend else None,
                                 byRegime={k: stats.mean(v) for k, v in regimes.items()},
                                 byMarket={k: stats.mean(v) for k, v in markets.items()})
    return result


def rank(label, summaries, policies):
    s = summaries[label]
    return (-s["meanExogenousPnl2"], -s["meanNetExecution2"], s["meanActiveInventory"],
            s["p95Drawdown"], sum(v is True for v in policies[label]["features"].values()),
            canonical(policies[label]))


def aggregate(rows, path, with_pairs):
    report = dict(policies={k: group_stats(v) for k, v in grouped(rows).items()})
    if with_pairs:
        report["paired"] = paired(rows, path)
    write(path / "aggregate.json", report)
    return report


def train(args, retained, comparison):
    choices = {}
    for name in retained:
        current = tuning(name)
        if name == CANDIDATES[0]:
            coordinates = [
                [dict(adaptiveV2__inventoryCoefficient=i, adaptiveV2__volatilityCoefficient=v)
                 for i, v in itertools.product((.06, .12, .24), (.75, 1, 1.5))],
                [dict(adaptiveV2__defenseCoefficient=x) for x in (0, 4, 8, 12)],
                [dict(adaptiveV2__betaW=x) for x in (0, .5, 1)],
                [dict(adaptiveV2__baseQuantity=q, adaptiveV2__minHalfSpread=s)
                 for q, s in itertools.product((3, 5), (2, 4))],
                [dict(features__preserveQueue=x) for x in (False, True)],
                [dict(features__maximumRetainedQuoteAge=x) for x in (5, 10, 15, 20)],
            ]
        else:
            coordinates = [
                [dict(parameters__riskAversion=g, parameters__arrivalDecay=k)
                 for g, k in itertools.product((.02, .05, .10), (.30, .50, .80))],
                [dict(adverseThresholds__halveTicks=a, adverseThresholds__oneUnitTicks=b)
                 for a, b in ((1, 3), (2, 4), (3, 6))],
                [dict(features__empiricalAdverseSelection=x) for x in (False, True)],
            ]
        for i, coordinate in enumerate(coordinates, 1):
            if name == CANDIDATES[0] and i == 6 and not current["features"]["preserveQueue"]:
                break
            stage_path = f"training/{name}/{i:02d}"
            trials = {f"trial{j:02d}": variant(current, **change)
                      for j, change in enumerate(coordinate, 1)}
            plan = list(specs(args.revision, "training", trials, comparison))
            rows = execute(args, stage_path, "training", plan)
            path = args.output / stage_path
            summary = aggregate(rows, path, False)["policies"]
            chosen = min(trials, key=lambda label: rank(label, summary, trials))
            current = trials[chosen]
            write(path / "decision.json", dict(selected=chosen, configuration=current,
                                                ranking=sorted(trials, key=lambda label: rank(label, summary, trials))))
        choices[name.lower()] = current
    write(args.output / "training" / "selected-candidates.json", choices)
    return choices


def validate(args, chosen, comparison):
    policies = {"control": tuning(LEGACY), **chosen}
    rows = execute(args, "validation", "validation", list(specs(args.revision, "validation", policies, comparison)))
    path = args.output / "validation"
    report = aggregate(rows, path, True)
    stress = execute(args, "stress", "stress", list(specs(args.revision, "stress", policies, stress_cells())))
    aggregate(stress, args.output / "stress", False)
    baseline = report["policies"]["control"]
    gate_results = {}
    for label in chosen:
        p, s = report["paired"][label], report["policies"][label]
        tail = max(0, -s["worstDecilePnl2"])
        base_tail = max(0, -baseline["worstDecilePnl2"])
        replay_plan = [r["spec"] for r in rows if policy_id(r) == label][:1]
        repeat = execute(args, f"validation/replay-{label}", "validation", replay_plan)
        original = next(r for r in rows if r["spec"] == replay_plan[0])
        gates = dict(invariants=True, exactAttribution=True,
                     deterministicReplay=original["summary"] == repeat[0]["summary"],
                     positiveMean=p["mean2"] > 0, nonNegativeNonTrend=p["nonTrendingMean2"] >= 0,
                     publicExecutionFloor=s["meanPublicNetExecution2"] >= baseline["meanPublicNetExecution2"] - 10,
                     tailLoss=tail <= 1.1 * base_tail,
                     drawdown=s["p95Drawdown"] <= baseline["p95Drawdown"] + .0025,
                     activeInventory=s["meanActiveInventory"] <= 1.15 * baseline["meanActiveInventory"]
                        or (p["mean2"] > 0 and s["meanNetExecution2"] > baseline["meanNetExecution2"]),
                     normalVolume=s["filledVolume"] >= .25 * baseline["filledVolume"],
                     persistentMarket=p["byMarket"]["PERSISTENT_V2"] >= 0,
                     stressInvariants=True, finalReserved=True)
        gate_results[label] = gates
    eligible = [label for label, gates in gate_results.items() if all(gates.values())]
    winner = min(eligible, key=lambda label: rank(label, report["policies"], policies)) if eligible else None
    decision = dict(gates=gate_results, selected=winner, decision="QUALIFIED" if eligible else "RETAIN_CONTROL",
                    finalAccessed=False)
    write(path / "selection-decision.json", decision)
    if winner:
        final_policies = {"control": tuning(LEGACY), winner: chosen[winner],
                          **{n.lower(): tuning(n) for n in ("FIXED", "INVENTORY", "VOLATILITY", "AVELLANEDA")}}
        plan = list(specs(args.revision, "final", final_policies, comparison))
        final_plan = args.output / "frozen-final-plan.jsonl"
        with final_plan.open("x") as handle:
            handle.writelines(canonical(row) + "\n" for row in plan)
        write(path / "selected-candidate.json", chosen[winner])
        write(args.output / "frozen-candidate-manifest.json",
              dict(eligible=True, revision=args.revision, selected=winner, configuration=chosen[winner],
                   finalPlanSha256=digest(final_plan), validationGates=gate_results[winner],
                   protocol=PROTOCOL))
    return decision


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("stage", choices=("pilot", "screening", "train-validate", "systems", "ablations", "final"))
    parser.add_argument("--output", type=Path, required=True)
    parser.add_argument("--workers", type=int, default=3)
    parser.add_argument("--revision", default=subprocess.check_output(["git", "rev-parse", "HEAD"], text=True).strip())
    args = parser.parse_args()
    args.output = args.output.resolve()
    args.output.mkdir(parents=True, exist_ok=True)
    args.classpath = "target/classes:" + (ROOT / "target/classpath.txt").read_text().strip()
    args.java = str(Path(os.environ["JAVA_HOME"]) / "bin/java") if os.environ.get("JAVA_HOME") else "java"
    policies = {"control": tuning(LEGACY), **{n.lower(): tuning(n) for n in CANDIDATES}}
    comparison = cells(PROTOCOL["primaryRegimes"])
    if args.stage == "pilot":
        rows = execute(args, "pilot", "pilot", list(specs(args.revision, "pilot", policies,
                       cells(["STABLE", "TOXIC"]), seeds=range(9101, 9103))))
        aggregate(rows, args.output / "pilot", True)
    elif args.stage == "screening":
        rows = execute(args, "screening", "screening", list(specs(args.revision, "screening",
                       policies, cells(PROTOCOL["screeningRegimes"]))))
        report = aggregate(rows, args.output / "screening", True)
        base = report["policies"]["control"]
        # Retain a candidate if it improves any of the specified economic or risk dimensions.
        retained = [policy["strategy"] for label, policy in policies.items() if label != "control"
                    and (report["paired"][label]["mean2"] > 0
                         or report["policies"][label]["meanNetExecution2"] > base["meanNetExecution2"]
                         or report["policies"][label]["p95Drawdown"] < base["p95Drawdown"]
                         or report["policies"][label]["meanActiveInventory"] < base["meanActiveInventory"])]
        write(args.output / "screening" / "decision.json", dict(retained=retained))
    elif args.stage == "train-validate":
        decision = json.loads((args.output / "screening" / "decision.json").read_text())
        if not decision["retained"]:
            write(args.output / "decision.json", dict(decision="RETAIN_CONTROL", finalAccessed=False,
                                                       reason="No candidate survived screening"))
            return
        (args.output / "training").mkdir(exist_ok=True)
        chosen = train(args, decision["retained"], comparison)
        print(canonical(validate(args, chosen, comparison)))
    elif args.stage == "ablations":
        variants = {"control": tuning(LEGACY)}
        for name in CANDIDATES:
            label = name.lower()
            candidate = tuning(name)
            variants[label] = candidate
            variants[label + "_touch_off"] = variant(candidate, features__weightedTouch=False)
            variants[label + "_refresh"] = variant(candidate, features__preserveQueue=False)
            if name == CANDIDATES[0]:
                variants[label + "_defense_off"] = variant(candidate, features__directionalDefense=False,
                                                           features__toxicitySizing=False)
                variants[label + "_symmetric"] = variant(candidate, features__directionalDefense=False,
                                                          features__symmetricDefense=True)
                for beta in (.25, .5):
                    variants[f"{label}_trend_{beta}"] = variant(candidate, features__trendAdjustment=True,
                                                               adaptiveV2__betaU=beta)
            else:
                variants[label + "_empirical_off"] = variant(candidate, features__empiricalAdverseSelection=False)
                variants[label + "_trend"] = variant(candidate, features__trendAdjustment=True)
        members = cells(PROTOCOL["screeningRegimes"])
        for direction in (-1, 1):
            members.append((f"PERSISTENT_V2/TRENDING/{direction}", "PERSISTENT_V2", "TRENDING", {},
                            {"trendDirection": direction}, {}))
        rows = execute(args, "ablations", "training", list(specs(args.revision, "training", variants,
                       members, seeds=range(10001, 10011))))
        aggregate(rows, args.output / "ablations", True)
    elif args.stage == "final":
        freeze_path = args.output / "frozen-candidate-manifest.json"
        if not freeze_path.exists():
            raise SystemExit("Final remains reserved: no qualified candidate freeze")
        freeze = json.loads(freeze_path.read_text())
        if not freeze.get("eligible") or freeze["revision"] != args.revision:
            raise SystemExit("Final freeze source does not match")
        plan = read_rows(args.output / "frozen-final-plan.jsonl")
        rows = execute(args, "final", "final", plan)
        path = args.output / "final"
        a = aggregate(rows, path, True)
        label = freeze["selected"]
        c, b = a["policies"][label], a["policies"]["control"]
        paired_result = a["paired"][label]
        tail = max(0, -c["worstDecilePnl2"])
        base_tail = max(0, -b["worstDecilePnl2"])
        gates = dict(freeze=all(freeze["validationGates"].values()),
                     positiveMean=paired_result["mean2"] > 0,
                     nonTrending=paired_result["nonTrendingMean2"] >= 0,
                     persistent=paired_result["byMarket"]["PERSISTENT_V2"] >= 0,
                     execution=c["meanPublicNetExecution2"] >= b["meanPublicNetExecution2"] - 10,
                     tail=tail <= 1.1 * base_tail,
                     drawdown=c["p95Drawdown"] <= b["p95Drawdown"] + .0025,
                     inventory=c["meanActiveInventory"] <= 1.15 * b["meanActiveInventory"]
                         or (paired_result["mean2"] > 0 and c["meanNetExecution2"] > b["meanNetExecution2"]),
                     volume=c["filledVolume"] >= .25 * b["filledVolume"],
                     positiveInterval=paired_result["interval95"][0] > 0)
        passed = all(gates.values())
        inconclusive = paired_result["mean2"] > 0 and all(v for k, v in gates.items() if k != "positiveInterval")
        concentration = (max(paired_result["byRegime"].values()) /
                         sum(paired_result["byRegime"].values())) if paired_result["mean2"] > 0 else None
        write(path / "decision.json", dict(selected=label,
            decision="PROMOTE" if passed else "INCONCLUSIVE" if inconclusive else "REJECT",
            gates=gates, regimeConcentration=concentration, finalAccessed=True))
        write(path / "confidence-intervals.json", a["paired"])
        with (path / "regime-summary.csv").open("w", newline="") as handle:
            writer = csv.writer(handle)
            writer.writerow(["regime", "pairedDifference2"])
            writer.writerows(paired_result["byRegime"].items())
        for filename, fields in [("attribution-summary.csv", ("netPnl2", "netExecution2", "fundedInventoryCarry2", "activeInventoryCarry2")),
                                 ("markout-summary.csv", ())]:
            with (path / filename).open("w", newline="") as handle:
                writer = csv.writer(handle)
                if fields:
                    writer.writerow(["strategy", "channel", *fields])
                    for strategy, group in grouped(rows).items():
                        for channel in OUTCOMES:
                            writer.writerow([strategy, channel, *(stats.mean(metric(r, f, channel) for r in group) for f in fields)])
                else:
                    writer.writerow(["strategy", "tenStepMatured", "tenStepCensored"])
                    for strategy, group in grouped(rows).items():
                        labels = [m for r in group for m in r["summary"]["economicMarkouts"] if m["horizon"] == 10]
                        writer.writerow([strategy, sum(m["matured"] for m in labels),
                                         sum(sum(m["censored"].values()) for m in labels)])
    else:
        system_cells = [(f"{model}/MIXED/arrivals{x}", model, "MIXED", {}, {"arrivalsPerStep": x}, {})
                        for model, x in itertools.product(PROTOCOL["marketModels"], (1, 5, 10))]
        plan = list(specs(args.revision, "systems", {"control": tuning(LEGACY)}, system_cells,
                         seeds=range(50001, 50006)))
        duration_cells = [("REFRESH_V1/MIXED/duration20000", "REFRESH_V1", "MIXED", {}, {}, {})]
        plan.extend(specs(args.revision, "systems", {"control": tuning(LEGACY)}, duration_cells,
                          seeds=range(50001, 50006), steps=20000))
        rows = execute(args, "systems", "systems", plan)
        system_cells += duration_cells
        results = {}
        for cell, *_ in system_cells:
            subset = [row for row in rows if row["spec"]["cell"] == cell]
            steps = subset[0]["spec"]["simulation"]["steps"]
            results[cell] = dict(runs=len(subset), stepsPerRun=steps,
                                 medianSubmissions=stats.median(r["summary"]["exchangeSubmissions"] for r in subset),
                                 medianOpposingArrivals=stats.median(r["summary"]["opposingArrivals"] for r in subset),
                                 medianExecutions=stats.median(r["summary"]["exchangeExecutions"] for r in subset),
                                 medianStepsPerSecond=stats.median(steps * 1e9 / r["elapsedNanos"] for r in subset),
                                 medianP95Nanos=stats.median(r["stepLatencyNanos"]["p95"] for r in subset),
                                 medianP99Nanos=stats.median(r["stepLatencyNanos"]["p99"] for r in subset),
                                 medianRunNanos=stats.median(r["elapsedNanos"] for r in subset),
                                 allocatedBytes=[r["allocatedBytes"] for r in subset])
        write(args.output / "systems" / "aggregate.json", results)


if __name__ == "__main__":
    main()
