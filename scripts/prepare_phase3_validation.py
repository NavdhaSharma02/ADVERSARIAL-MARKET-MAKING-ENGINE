#!/usr/bin/env python3
"""Prepare the frozen Phase III validation manifest and plan; does not execute runs."""
import argparse
import copy
import hashlib
import itertools
import json
import subprocess
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]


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


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--output", type=Path, default=ROOT / "results/phase3/validation")
    args = parser.parse_args()
    out = args.output.resolve()
    out.mkdir(parents=True, exist_ok=True)
    revision = subprocess.check_output(["git", "rev-parse", "HEAD"], cwd=ROOT, text=True).strip()
    selected_path = ROOT / "results/phase2/continuation/training/selected-candidates.json"
    selected_bytes = selected_path.read_bytes()
    selected = json.loads(selected_bytes)
    policies = {"control": control(), "adaptive_fixed": control("ADAPTIVE_FIXED")}
    policies["adaptive_v2"] = copy.deepcopy(selected["adaptive_v2"])
    policies["adaptive_side_aware"] = copy.deepcopy(selected["adaptive_side_aware"])
    protocol_path = ROOT / "experiments/phase3-validation-protocol.json"
    protocol_bytes = protocol_path.read_bytes()
    rows = []
    regimes = ["STABLE", "TRENDING", "MEAN_REVERTING", "HIGH_VOLATILITY",
               "LOW_LIQUIDITY", "SHOCK", "TOXIC", "AGGRESSIVE", "MIXED"]
    for model, regime in itertools.product(("REFRESH_V1", "PERSISTENT_V2"), regimes):
        directions = (1, -1) if regime == "TRENDING" else (None,)
        for direction in directions:
            direction_name = "UP" if direction == 1 else "DOWN" if direction == -1 else "NONE"
            cell = f"{model}/{regime}/{direction_name}"
            for seed in range(50001, 50051):
                for label, policy in policies.items():
                    simulation = dict(seed=seed, steps=2000, strategy=policy["strategy"],
                                      regime=regime, latencySteps=2, feeBps=1, volatility=2,
                                      liquidity=30, defenseEnabled=True)
                    market = dict(model=model, cancellationProbability=.10, externalTtl=30,
                                  repricingTicks=8, arrivalsPerStep=1, trendDirection=direction,
                                  competitorPlacementLatency=None, competitorCancellationLatency=None)
                    rows.append(dict(id=f"{label}/{cell}/{seed}", cell=cell, revision=revision,
                                     simulation=simulation,
                                     opponents=dict(weights={}, quantityMultiplier=1),
                                     features=policy["features"], parameters=policy["parameters"],
                                     market=market, adaptiveV2=policy["adaptiveV2"],
                                     adverseThresholds=policy["adverseThresholds"]))
    plan = "".join(canonical(row) + "\n" for row in rows).encode()
    plan_path = out / "configuration.jsonl"
    manifest_path = out / "frozen-manifest.json"
    if plan_path.exists() or manifest_path.exists():
        raise SystemExit("refusing to overwrite a frozen Phase III plan")
    plan_path.write_bytes(plan)
    manifest = dict(
        protocol="AMME_PHASE3_BOUNDED_VALIDATION_V1", stage="PHASE3_VALIDATION",
        sourceRevision=revision, runCount=len(rows), seedRange=[50001, 50050],
        reservedFinalSeeds=[30001, 30100], protocolSha256=sha(protocol_bytes),
        selectedR3ParametersSha256=sha(selected_bytes), configurationSha256=sha(plan),
        strategies=list(policies), scenarioCellCount=20,
        scenarioWeights="one equally weighted row per model x regime x explicit trending direction x seed",
        configuration=policies, validationNotYetStarted=True)
    manifest_path.write_text(json.dumps(manifest, indent=2) + "\n")
    print(json.dumps({"runs": len(rows), "scenarioCells": 20,
                      "configurationSha256": manifest["configurationSha256"],
                      "protocolSha256": manifest["protocolSha256"],
                      "sourceRevision": revision, "validationNotYetStarted": True}, indent=2))


if __name__ == "__main__":
    main()
