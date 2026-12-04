#!/usr/bin/env python3
"""Freeze the one-shot final plan only when the validation decision qualifies."""
import copy
import hashlib
import itertools
import json
import subprocess
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
OUT = ROOT / "results/phase3/final"


def canonical(value):
    return json.dumps(value, sort_keys=True, separators=(",", ":"), allow_nan=False)


def sha(data):
    return hashlib.sha256(data).hexdigest()


def control(strategy="ADAPTIVE_CONTROL"):
    return {
        "strategy": strategy,
        "features": dict(inventorySkew=True, volatilitySpread=True, toxicityDefense=True,
                         trendAdjustment=True, weightedTouch=True, directionalDefense=True,
                         toxicitySizing=True, empiricalAdverseSelection=False,
                         preserveQueue=False, maximumRetainedQuoteAge=15, symmetricDefense=False),
        "parameters": dict(riskAversion=.05, arrivalDecay=.5, baseSize=5, fixedHalfSpread=3),
        "adaptiveV2": dict(betaW=.5, betaU=0, inventoryCoefficient=.12,
                           volatilityCoefficient=1, latencyCoefficient=.2,
                           defenseCoefficient=8, minHalfSpread=2, maxHalfSpread=100,
                           baseQuantity=5),
        "adverseThresholds": dict(halveTicks=2, oneUnitTicks=4),
    }


def baseline(strategy):
    config = control(strategy)
    if strategy in ("FIXED", "VOLATILITY"):
        config["features"]["trendAdjustment"] = False
    if strategy == "INVENTORY":
        config["features"]["trendAdjustment"] = False
        config["features"]["volatilitySpread"] = False
    if strategy == "AVELLANEDA":
        config["features"]["trendAdjustment"] = False
        config["features"]["toxicityDefense"] = False
        config["features"]["directionalDefense"] = False
        config["features"]["toxicitySizing"] = False
    return config


def main():
    OUT.mkdir(parents=True, exist_ok=True)
    plan_path = OUT / "configuration.jsonl"
    freeze_path = OUT / "frozen-manifest.json"
    if plan_path.exists() or freeze_path.exists():
        raise SystemExit("refusing to overwrite a Phase III final plan")
    decision_path = ROOT / "results/phase3/validation/selection-decision.json"
    decision_bytes = decision_path.read_bytes()
    decision = json.loads(decision_bytes)
    if decision.get("decision") != "QUALIFIED" or not decision.get("selectedCandidate"):
        raise SystemExit("Phase III validation did not qualify a candidate; final seeds remain reserved")
    label = decision["selectedCandidate"]
    gates = decision["eligibilityGates"][label]
    mandatory = {key: value for key, value in gates.items()
                 if key != "regimeConcentrationRestrictsGeneralization"}
    if not all(value is True for value in mandatory.values()):
        raise SystemExit("selected candidate has a failed mandatory validation gate")
    selected_strategy = label.upper()
    code_revision = subprocess.check_output(["git", "rev-parse", "HEAD"], cwd=ROOT, text=True).strip()
    selected_file = ROOT / "results/phase3/evidence/r3-selected-candidates.json"
    selected_bytes = selected_file.read_bytes()
    selected = json.loads(selected_bytes)
    policies = {
        "control": control(),
        "adaptive_fixed": control("ADAPTIVE_FIXED"),
        label: copy.deepcopy(selected[label]),
        "fixed": baseline("FIXED"),
        "inventory": baseline("INVENTORY"),
        "volatility": baseline("VOLATILITY"),
        "avellaneda": baseline("AVELLANEDA"),
    }
    rows = []
    regimes = ["STABLE", "TRENDING", "MEAN_REVERTING", "HIGH_VOLATILITY",
               "LOW_LIQUIDITY", "SHOCK", "TOXIC", "AGGRESSIVE", "MIXED"]
    for model, regime in itertools.product(("REFRESH_V1", "PERSISTENT_V2"), regimes):
        directions = (1, -1) if regime == "TRENDING" else (None,)
        for direction in directions:
            direction_name = "UP" if direction == 1 else "DOWN" if direction == -1 else "NONE"
            cell = f"{model}/{regime}/{direction_name}"
            for seed in range(30001, 30101):
                for run_label, policy in policies.items():
                    rows.append({
                        "id": f"{run_label}/{cell}/{seed}", "cell": cell, "revision": code_revision,
                        "simulation": dict(seed=seed, steps=2000, strategy=policy["strategy"],
                                            regime=regime, latencySteps=2, feeBps=1, volatility=2,
                                            liquidity=30, defenseEnabled=True),
                        "opponents": dict(weights={}, quantityMultiplier=1),
                        "features": policy["features"], "parameters": policy["parameters"],
                        "market": dict(model=model, cancellationProbability=.10, externalTtl=30,
                                        repricingTicks=8, arrivalsPerStep=1, trendDirection=direction,
                                        competitorPlacementLatency=None, competitorCancellationLatency=None),
                        "adaptiveV2": policy["adaptiveV2"],
                        "adverseThresholds": policy["adverseThresholds"],
                    })
    plan = "".join(canonical(row) + "\n" for row in rows).encode()
    plan_path.write_bytes(plan)
    protocol = ROOT / "experiments/phase3-final-protocol.json"
    manifest = {
        "protocol": "AMME_PHASE3_HELD_OUT_FINAL_V1", "stage": "PHASE3_FINAL",
        "eligible": True, "validationDecision": "QUALIFIED", "selectedStrategy": selected_strategy,
        "codeRevision": code_revision, "validationSourceRevision": decision["sourceRevision"],
        "validationDecisionSha256": sha(decision_bytes), "validationGates": gates,
        "regimeConcentrationRestrictsGeneralization": gates["regimeConcentrationRestrictsGeneralization"],
        "selectedR3ParametersSha256": sha(selected_bytes), "protocolSha256": sha(protocol.read_bytes()),
        "finalPlanSha256": sha(plan), "finalSeeds": [30001, 30100], "runCount": len(rows),
        "scenarioCellCount": 20, "strategies": [policy["strategy"] for policy in policies.values()],
        "configuration": policies, "finalSeedsNotYetStarted": True,
    }
    freeze_path.write_text(json.dumps(manifest, indent=2) + "\n")
    print(json.dumps({key: manifest[key] for key in
                      ("selectedStrategy", "codeRevision", "validationSourceRevision",
                       "finalPlanSha256", "runCount", "scenarioCellCount",
                       "regimeConcentrationRestrictsGeneralization", "finalSeedsNotYetStarted")}, indent=2))


if __name__ == "__main__":
    main()
