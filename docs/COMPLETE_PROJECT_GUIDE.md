# Complete project guide

> Phase II continuation: see [continuation guide](PHASE2_CONTINUATION.md), [task tracker](PHASE2_TASK_TRACKER.md) and [verification](PHASE2_VERIFICATION.md) for newer implementation and evidence. Earlier measurements below retain their original scope.

This is an implementation, an experiment and a learning resource. It is not a live trading product or a validated source of financial returns. Start with the actual commands, then learn enough to challenge their outputs.

## Study route
1. Read README and ASSESSMENT_REQUIREMENTS to know the exact claim and what the PDF does not specify. Run `make run` and save your own output.
2. Read MARKET_MAKING_FROM_SCRATCH. Calculate bid/ask spread, adverse-selection example and starting funded equity yourself.
3. Read DATA_STRUCTURES_AND_ALGORITHMS, then domain/Order and OrderBook. Trace OrderBookTest by hand, then run its focused Maven test. Predict a cancel/replace's priority before executing it.
4. Read RISK_MANAGEMENT, Ledger and FillProcessor. Independently reconcile a partial buy/sell with fees. Explain the regression for overflowing sell proceeds and why the local passive-order assumption matters.
5. Read FINANCIAL_MATHEMATICS and STRATEGY_DESIGN. Derive units, effective horizon and outward rounding. Vary gamma through the lab and predict direction of skew/spread, not exact future profitability.
6. Read ARCHITECTURE and IMPLEMENTATION_WALKTHROUGH, then Simulator.step, PublicMarket and OpponentModel. Identify every private/public boundary. Replay a fixed seed in separate JVMs.
7. Read ADVERSARIAL_DEFENSE, ToxicityMonitor, MarkoutTracker and their independent examples. Explain censoring and why detection labels stay offline.
8. Read TESTING and INVARIANTS. Run the random sequence property; deliberately propose a counterexample that the naive two-order test would miss. Learn what tests do not prove.
9. Read DASHBOARD/API_REFERENCE and SimulationService. Use all seven views, compare actual results, export, pause, stop and replay. Explain SSE backpressure and the compression regression.
10. Read BENCHMARKS, CONCURRENCY_AND_JVM and SCALABILITY. Re-run the matrix, compare your environment, inspect JFR and distinguish rate/latency/virtual-time units.
11. Read all ADRs, RESEARCH and KNOWN_LIMITATIONS. Explain a rejected library in terms of workload, rather than popularity.
12. Practice INTERVIEW_PREPARATION and TECHNICAL_DEFENSE, then personalize RESUME_PROJECT only with claims you can reproduce. Review AI_ASSISTANCE_LOG honestly.
13. Read FINAL_AUDIT, DEPLOYMENT, TOURNAMENT_INTEGRATION and SUBMISSION. Confirm coordinator deadline/access, freeze the correct commit and send its SHA separately. Never push after the cutoff.

## Evidence navigation
Source map: CODEBASE_MAP. Financial raw data: results/benchmark.json and strategy-summary.csv. Model search: results/calibration.json. Sample: results/sample.json. JMH: results/jmh.json. Profiling: results/jfr-summary.txt; regenerate ignored engine.jfr with make profile. Browser: results/browser-qa.json and docs/screenshots. Build timings and test summaries: results/build-timings.json and verification.json. A missing artifact is not evidence of passing; FINAL_AUDIT records actual status.

## What you should be able to do unaided
Draw the data/control boundaries; implement FIFO partial fill and explain cancellation; derive reservation worst cases; reconcile exact ledger identity; explain AS units and limitations; distinguish depth imbalance from signed flow; diagnose duplicate execution and stale arrival; interpret losing benchmarks; reproduce a real bug regression; and implement a small changed constraint with tests. Keep a personal reviewed-files checklist outside the AI execution log. Do not describe AI-executed review as your own personal verification.

## Phase II foundation

For the Phase II foundation, read PHASE2_IMPLEMENTATION_REPORT, then reproduce the three worked P&L examples and half-cent fixture in PnlAttributionTrackerTest. Use PHASE2_EXPERIMENT_RESULTS when discussing the corrected observation policy.

## Phase II continuation — learning path

Start with `PHASE2_CONTINUATION.md`, then read `MarketObservation`, `EconomicMarkoutTracker`, `QuoteIntent`, the two candidate strategies and `Simulator`. A market observation contains only information available at its event sequence. A fill is associated with the public reference captured before its matching submission. A ten-step outcome is eligible only if both that reference and the reference exactly ten steps later are valid. A missing exact-horizon observation is censored. The ledger still settles the fill and attribution still reconciles using its valuation policy.

For a practical walkthrough, consider a buy of two units at 10000 cents when the valid pre-match midpoint is 20001 doubled cents. Its initial gross execution edge is two doubled cents, equivalent to one cent in total. Actual execution fees are deducted separately. If the exact ten-step reference is invalid, there is no eligible ten-step estimator update, even though cash and inventory have changed and the attribution identity remains defined.

The candidate strategy obtains a public observation and returns independent bid and ask intentions. The simulator schedules the intentions. On arrival it checks the current observation, age and opposite touch, then asks the risk engine to reserve resources. Accepted orders join FIFO price levels. Executions update the ledger once, record attribution against the pre-match reference and schedule eligible markout evaluation. Dashboard publications are immutable snapshots and the offline experiment runner checks paired exogenous path fingerprints.

The validation result illustrates why a single profit figure is insufficient. Both candidates showed positive mean paired exogenous P&L differences, yet their public net execution contribution fell below the specified control floor. The recorded decision retains control and leaves the final seed split unused. Study the raw `validation/aggregate.json`, `selection-decision.json`, and individual `runs.jsonl` entries alongside `PHASE2_EXPERIMENT_RESULTS.md` before making performance claims.
