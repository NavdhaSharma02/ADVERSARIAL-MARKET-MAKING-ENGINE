# Phase II continuation guide

This document describes the continuation at source checkpoint `4ad0924`. The original Phase I and financial-foundation evidence remains in the repository. The current experiment artifacts are under `results/phase2/continuation` and carry their own source revision and seed manifests. Candidate strategies are experimental until the validation and final gates establish otherwise.

## Reading the market

A two-sided book contains the highest bid and lowest ask. Their sum is the midpoint in doubled cents. For bid 10000 cents and ask 10001 cents, the midpoint is 20001 doubled cents, or 10000.5 cents. Keeping the doubled value preserves half-cent precision in attribution. `MarketObservation` captures a coherent public view, including freshness, observation sequence, displayed depth and signed aggressive trade flow. A carried reference can value inventory, but cannot create an eligible training label.

`EconomicMarkoutTracker` records the pre-match reference for each execution. At an exact horizon it either produces the economic outcome or records invalid fill reference, invalid horizon reference or terminal censoring. It does not seek a later valid observation. Legacy diagnostic markouts retain their earlier meaning. Attribution and settlement remain independent of whether a markout is usable.

## From a signal to an order

`AdaptiveV2Strategy` starts from the midpoint, optionally adjusts its center by weighted touch, trend and inventory, then adds volatility, fees and latency to its half-spread. Toxicity multiplied by negative signed flow increases bid risk, while toxicity multiplied by positive signed flow increases ask risk. A bid and ask each receive their own price and quantity. For example, toxicity 0.5 and signed flow +0.8 give ask risk 0.4 and bid risk 0. A defense coefficient of 8 adds 3.2 cents to the ask half-spread before tick rounding. The sizing rule applies inventory and toxicity reductions together.

`AdaptiveSideAwareStrategy` uses an inventory-sensitive reservation center and an Avellaneda–Stoikov-inspired base spread. Its per-side adjustment comes from an estimator trained only on matured eligible economic outcomes. Thresholds control when expected adverse cost reduces size. Predictions are recorded before their outcomes mature. Each new simulator owns a new estimator. Both candidate policies use `QuoteIntent` and pass through the independent risk gate. They do not receive latent price, opponent identity or future labels.

## Event ordering and queues

A single writer processes the virtual clock. Due acknowledgements are delivered before newly generated flow at each step. A delayed intention is checked against the current public reference, current opposite touch, age and risk limits at admission. A surviving order may retain its identity and queue position only while it satisfies the refresh policy. Additional size requires a new queue position. Persistent market liquidity uses seeded keyed draws and retains surviving external orders. A SHA-256 fingerprint covers the complete exogenous reference path for paired runs.

## Reproduction and evidence

Run `make test` for the core and integration checks. Source `scripts/env.sh` before invoking Java or `scripts/run_phase2.py`. The experiment driver stores configuration, raw rows and manifests for each stage. Its screening, training, validation and stress splits are fixed in `experiments/phase2-seeds.json`; final seeds require the frozen validation manifest. `python3 scripts/publish_phase2.py` derives the compact dashboard publication from completed local results. The public and exogenous references are separate valuation channels, and the synthetic exogenous reference is a research construct.

The corrected screening compared three policies across 300 runs. It retained both experimental candidates for training. This screening is development evidence, not a held-out promotion result. The earlier run made before the scheduler correction is retained in `superseded-scheduler` and is excluded from the current decisions. Follow `PHASE2_TASK_TRACKER.md`, `PHASE2_VERIFICATION.md` and the generated decision files for the latest completed stage.
