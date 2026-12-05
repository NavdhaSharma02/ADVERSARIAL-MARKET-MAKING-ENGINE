# Orchid — complete project guide

> Phase II continuation: see [continuation guide](PHASE2_CONTINUATION.md), [task tracker](PHASE2_TASK_TRACKER.md) and [verification](PHASE2_VERIFICATION.md) for newer implementation and evidence. Earlier measurements below retain their original scope.

This is an implementation, an experiment and a learning resource. It is not a live trading product or a validated source of financial returns. Start with the actual commands, then learn enough to challenge their outputs.

The current product name is Orchid, with the descriptor “Market Making & Risk Intelligence.” Earlier commits and Java package names use AMME (Adversarial Market-Making Engine); those historical names remain unchanged. Current candidate-facing identity is NAVDHA SHARMA, 23BCT0133, VIT Vellore. The assessment application remains simulation-only and is not an official Yubi product.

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

## Market mechanics from first principles

An order book holds instructions to buy or sell. A bid is a limit on a purchase price and an ask is a limit on a sale price. The best bid is the highest resting bid, and the best ask is the lowest resting ask. If they are 99.98 and 100.02, the midpoint is 100.00 and the quoted spread is 0.04. A market maker places orders on both sides and may earn execution edge when orders execute near a stable reference. Price changes, inventory, fees, queue position and competing orders can overwhelm that edge.

The engine stores cents and whole units as checked integers. A bid at 9,998 cents for three units has 29,994 cents of gross notional. The exchange uses ordered price maps and FIFO queues, so the oldest order at the best price executes first. A market order can consume several resting orders and produce several execution records. Cancellation removes the remaining quantity. Price changes and quantity increases lose priority under the documented amendment policy. `OrderBook` owns these transitions and `OrderBookTest` exercises priority, expiry, self-trade prevention and aggregate overflow.

A market maker is exposed to adverse selection when a counterparty trades with better information about the next price movement. Suppose an ask executes at 100.02 and a valid midpoint ten steps later is 100.20. The subsequent midpoint movement is unfavorable to the seller even though the sale initially captured half the displayed spread. A markout describes this subsequent movement. It is a diagnostic and is not deducted again from P&L, because the inventory revaluation already reflects the price movement.

## Observations, references and exact outcomes

`MarketObservation` is the public snapshot at a specific event sequence. It contains the touch, available displayed depth and a `ReferencePrice`. The simulator retains a last valid reference if the book becomes one-sided. That carried value is usable for continuity of financial valuation, and its validity and age identify that it is not a fresh observation. The strategy does not receive latent simulator price, future references or opponent identity.

A midpoint can be half a cent. The engine therefore represents it in doubled cents. For bid 10,000 and ask 10,001 cents, `mid2 = 20,001`. A buy of two units at 10,000 has a gross execution edge of `2 × (20,001 − 20,000) = 2` doubled cents, equivalent to one cent before fees. Exact integer arithmetic retains the half-cent term. The ledger itself still settles cash and fees in integer cents.

`EconomicMarkoutTracker` records the pre-match reference and each individual fill. It examines horizons 1, 5, 10 and 25 steps. A fill with an invalid initial reference is censored. A valid fill is censored at a horizon whose reference is invalid, and a horizon beyond termination is terminally censored. It never substitutes a later observation. `EconomicMarkoutTrackerTest` verifies invalid, terminal and half-cent cases. This eligibility rule governs learning labels while attribution continues to reconcile independently.

## Two valuation channels and accounting

The ledger records cash, inventory and fees. Its average-cost method assigns acquisition cost to sold units, with checked arithmetic and duplicate execution protection. Equity at a chosen mark is cash plus inventory times that mark. The public channel uses the observable book reference. The exogenous channel uses the simulator research reference and is available to offline analytics, not to strategies. Synthetic exogenous value is a modeling assumption, so neither channel establishes real-market fair value.

The attribution tracker decomposes net marked P&L into execution edge, funded inventory carry, active inventory carry and fees. Funded carry is the movement of the initial 50 units. Active carry reflects the difference between actual inventory and those initial units. For example, if initial equity is 15,000, the final marked equity is 14,990, and fees are 2, the components must sum to −10 after fees. A zero residual tests this identity. Both channels are checked on every saved experiment row by `scripts/audit_phase2_results.py`.

## From information to an order

1. The virtual clock advances and the exchange expires eligible orders.
2. The simulator evolves the synthetic reference and processes scheduled market activity.
3. A coherent public observation is captured without advancing the once-per-step EWMA merely because it was read.
4. The strategy returns a `QuoteIntent` with independent bid and ask price/quantity pairs. `QuoteDecision` records the applicable side rule. A null price requires zero quantity.
5. An intention travels through the configured simulated delay. On delivery the current public reference, age, opposite touch and passivity are checked again.
6. The independent risk gate considers reserved cash, inventory, possible outstanding fills, order count, notional limits, stale data and breaker state. A strategy cannot directly settle a fill.
7. An admitted order joins its FIFO queue. A suitable surviving order can retain its position without increasing its quantity at that position.
8. Every owned execution updates settlement once, is attributed using the pre-match reference and schedules economic markouts. Immutable publications supply the REST/SSE dashboard.

An invalid or stale observation produces no candidate quote. An ask can be omitted for unavailable sell inventory, and either side can be omitted when its required protection exceeds the maximum spread. A risk rejection after a strategy intention is a separate event. Candidate-side reasons are recorded at the actual decision rule. Legacy strategy adapters use a generic reason if a side is omitted.

## Candidate strategy mathematics

Candidate A starts from midpoint `m` and displayed weighted touch `W = (ask × bidQuantity + bid × askQuantity) / (bidQuantity + askQuantity)`. A weighted-touch coefficient moves the center toward `W`. Optional trend is bounded, and inventory skew moves the reservation center down when holdings exceed 50. Volatility, the quote fee buffer and latency widen the base half-spread. With toxicity `T = 0.5` and signed aggressive flow `F = 0.8`, directional bid risk is zero and ask risk is `0.4`. At defense coefficient 8, the ask receives 3.2 additional cents before tick rounding. Inventory and toxicity quantity factors multiply, avoiding the historical adaptive control’s quantity overwrite. The symmetric ablation applies `T × abs(F)` to both sides and is disabled by default.

Candidate B uses an Avellaneda–Stoikov-inspired reservation center and base spread. The classical model assumes a stylized price process and order-arrival intensity. The implementation uses a bounded effective horizon and observed volatility, then adds a side-specific adverse-cost estimate. Each eligible matured fill updates its side and imbalance bucket. Before 20 observations on a side the estimate is zero. A bucket estimate is shrunk toward the side-wide estimate with strength 20. The strategy records predictions before outcomes are observed. `AdverseSelectionEstimatorTest` checks warm-up, side separation and shrinkage. The model is an approximation for a finite FIFO simulator and does not guarantee an optimal live-market quote.

## Why validation retained the control

The experiment protocol freezes seed ranges before running. Screening and training use 10001–10030, validation uses 20001–20030, stress uses 40001–40020 and the bootstrap RNG is 900001. Complete seed blocks, rather than individual correlated regime outcomes, are resampled for the confidence interval. Final seeds 30001–30100 remain reserved because neither candidate met every validation gate.

Each validation policy has 540 runs across 30 seeds, nine regimes and two liquidity models. Candidate A and B had positive paired mean exogenous P&L differences. Their public-reference net execution contribution nevertheless fell more than five cents per run below control. Both failed the predeclared floor. `selection-decision.json` therefore records `RETAIN_CONTROL`. The conclusion is a failed promotion gate under this simulator; it is not a tournament result or proof that one strategy is profitable in a real market.

The estimator bucket report groups previously recorded predictions and uses seed-block bootstrap intervals. Bucket composition differs across regimes and the zero bucket contains warm-up observations. Compare counts and intervals before claiming that predicted cost orders future outcomes. The 4+ cent bucket has substantially worse mean selection than the [2,4) bucket in this validation sample, but observational bucket differences do not prove a causal improvement.

## Replay, testing and performance

A seed and configuration fix the virtual event schedule and separate random streams. Paired runs compare complete exogenous-path SHA-256 fingerprints. The simulator is single-writer, so its financial state does not depend on dashboard scheduling. Independent simulations may run concurrently. An asynchronous exchange adapter would require explicit acknowledgement, recovery and reconciliation semantics beyond this local simulator.

Run `make test` for Java tests and submission checks, and run `npm test` plus `npm run typecheck` inside `dashboard`. Unit tests cover strategy arithmetic and ledger behavior. Property tests generate order and accounting sequences. Integration tests exercise delayed delivery, multiple fills and the API. Browser tests operate the running application and preserve screenshots. These are empirical checks and do not constitute formal proof.

JMH reports warmed microbenchmarks for a 100-step simulator call, FIFO match and ledger round trip. Full-engine step rates, simulated latency, measured wall time, peak RSS and JFR allocation samples answer different questions. The 100,000-step test retained 1,165,234 order IDs and entered the circuit breaker. Exact duplicate protection explains the growth, and a bounded chart history does not bound identity memory. `RetainedHeapProbe` observes whole used heap after a requested GC while keeping the simulator reachable. That measurement is not an exact object-by-object retained-size proof.

## Interview exercises

Trace a two-fill match through `Simulator.submit`, reference capture, `FillProcessor`, ledger and attribution. Explain why a duplicate execution cannot settle twice. Then modify a candidate’s maximum spread in a temporary branch and predict which quote side is omitted before running `CandidateStrategyTest`. Finally, explain the failed validation gate using both public and exogenous result fields. Distinguish work you have personally reproduced from AI-assisted implementation and review.

## Final Phase III results and decision

A later owner-authorized experiment used fresh validation seeds 50001–50050 and then, after validation qualification, one held-out run over 30001–30100. This does not alter Phase II's earlier RETAIN_CONTROL decision. ADAPTIVE_V2's final exogenous mean was −4,870.72 cents/run (95% seed-block CI −5,934.96 to −3,813.74), versus −14,017.92 for the control; paired improvement was +9,147.19 cents (95% CI +9,034.00 to +9,263.06). The relative gates passed, but the negative absolute mean means no absolute profitability claim is supported. More than 70% of positive advantage came from TRENDING, restricting generalization. The complete plan, per-run results and selection logic are in `experiments/phase3-final-protocol.json`, `results/phase3/final/` and `docs/PHASE3_EVIDENCE_INDEX.md`. Do not rerun or tune on the consumed final range.

The Phase III decision gate was designed prospectively after the earlier Phase II gate showed a limitation: its near-absolute execution-income floor plus separate volume minimum could reject a low-activity strategy regardless of its per-unit execution quality. The Phase II criteria were kept for that historical decision. Phase III separately froze total P&L, per-unit execution, participation, tail, inventory, drawdown and generalization criteria before fresh validation.
