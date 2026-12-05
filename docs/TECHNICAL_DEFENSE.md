# Adversarial Market-Making Engine — technical defense

> Phase II continuation: see [continuation guide](PHASE2_CONTINUATION.md), [task tracker](PHASE2_TASK_TRACKER.md) and [verification](PHASE2_VERIFICATION.md) for newer implementation and evidence. Earlier measurements below retain their original scope.

## 30 seconds
“Adversarial Market-Making Engine is my simulation-only Java 21 market-making research project: it combines a deterministic FIFO exchange, independent risk controls, exact accounting and a connected seven-view terminal. ADAPTIVE_V2 was promoted relative to the synthetic control under a frozen protocol, but both absolute exogenous P&L means were negative, so absolute profitability is not established. Phase II’s separate historical decision remains control-retained. The official tournament protocol is unavailable.”

## Two minutes
Start with the economic problem: a bid/ask spread compensates immediacy but creates inventory and information exposure. Explain why a maker buying9998 can still lose when the next midpoint is9990. Show the one-writer pipeline: public book→estimators→quote intention→latency→risk reservation→FIFO execution→deduplicated ledger→invariants→immutable publication. Contrast fixed spread with bounded AS inventory skew and adaptive public flow/depth/cost buffers. Explain integer cents, conservative split-fill fees and funded initial inventory. Finish with actual tests, five-seed/nine-regime results, one genuine audit fix, and the synthetic/tournament limitations.

## Five-minute architecture explanation
Spend45 seconds on public versus private data: latent fair belongs to environment/informed opponents, PublicMarket excludes it. Spend60 seconds on TreeMap/FIFO/ID indexing and maker-price partial fills. Spend60 seconds on independent reservations and exact average-cost reconciliation. Spend45 seconds on AS units and the bounded effective horizon. Spend45 seconds on immutable streaming and the gzip integration bug. Use the last45 seconds to separate JMH operation cost, full-step percentiles, virtual latency and the absence of real-market/tournament evidence. Draw ARCHITECTURE.md rather than improvising extra services.

## Ten-minute presentation with explicit evidence
- 0:00–1:00: state Problem3 and assessment weights; show traceability matrix and missing official tournament interface.
- 1:00–2:00: teach bid/ask/FIFO and the adverse-selection numerical example.
- 2:00–3:00: walk Simulator.step stage ordering; latency preserves fillable existing orders.
- 3:00–4:00: derive cash/inventory reservations and split-fill rounding; reconcile one buy/sell in Ledger.
- 4:00–5:00: derive AS reservation/spread units, explain effective horizon/clamps and why no optimality claim follows.
- 5:00–6:00: contrast weighted touch, signed flow, book imbalance and offline markouts. Show why one jump is not a classifier.
- 6:00–7:00: open the actual connected terminal; pause, resume, stop, replay and show options in exported JSON.
- 7:00–8:00: show raw benchmarks, uncertainty, losses and buy-and-hold comparison. Separate financial scenario variability from measured JVM latency.
- 8:00–9:00: show the independent audit counterexamples and regression tests, including gzip idle-stream buffering.
- 9:00–10:00: explain retained-ID memory, synthetic LP/latency assumptions, official adapter checklist and a live-change plan.

Do not rush through equations you cannot explain. Practice each numerical example without referring to generated prose. The ten-minute outline is a presentation plan, not evidence that the candidate has delivered it.

## Live demonstration
1. `make run`; explain sample seed/config, deterministicReplay flag, actual P&L and fees.
2. `make test`; open RiskManagerTest, StatefulBookPropertiesTest and AnalyticsTest.
3. Start `make server` and `make dashboard` in two terminals, or `docker compose up --build` once Docker prerequisites are available. Clearly show SIMULATION label.
4. Laboratory: set seed, select informed opponent and gamma, run; pause to show fixed virtual step, resume, stop to show released reservations.
5. Replay same config; inspect immutable snapshots/audit and matured markouts. Export JSON and reconcile net P&L to final equity.
6. Compare all five strategies under one config; show a losing regime deliberately. Explain why this is not tournament ranking.
7. Open results/benchmark.json, strategy-summary.csv, jmh.json and JFR summary. State exact environment and measurement units before a number.
8. End with TOURNAMENT_INTEGRATION and known limitations, rather than promising deployment readiness.

## Equations to write unaided
`equity=cash+q×mid`; `netPnl=realized+unrealized−fees`; `worstQ=q+outstandingBuys`; `cashReserve=Σ(limit×remaining+remaining×ceil(limit×bps/10000))`; `v_t=.94v_(t−1)+.06Δm²`; `r=m−(q−q*)gamma sigma²tau`; `half=.5gamma sigma²tau+log1p(gamma/k)/gamma`; `weightedTouch=(ask×bidQty+bid×askQty)/(bidQty+askQty)`; `markout=z(futureMid−fillPrice)`.

## Critical source and difficult questions
Inspect OrderBook.submit/amend, RiskManager.reserve/verify, Ledger.apply/verify, FillProcessor.apply, Simulator.step/stop/summary, Strategies.create, ToxicityMonitor.observe and SimulationService.advance/publish. Ask: “What if a fill changes cash after another order reserved it?”, “What if an execution ID is reused with different content?”, “What if the midpoint cannot be observed on both sides?”, “How does zero latency differ from guaranteed acceptance?”, “Why can relative P&L be positive while excess over buy-and-hold is negative?” Answers are in the linked preparation guide and code; derive them, do not memorize slogans.

Common traps: claiming fees are included when quoting gross realized P&L; calling a weighted touch the complete microprice; calling a score a malicious-actor probability; treating per-step equity-change ratios as annualized return Sharpe; calling after-run heap peak memory; calling simulation steps exchange events; claiming bounded snapshots mean bounded dedup state; claiming a15% breaker guarantees a15% liquidation-loss ceiling; claiming a Dockerfile alone proves execution; claiming an embedded previous SHA is the final self-identifying commit.

Live exercises and honest limitations are in INTERVIEW_PREPARATION.md, KNOWN_LIMITATIONS.md and FINAL_AUDIT.md. The official wire adapter, real-data calibration and durable recovery remain future engineering work.

## Phase II demonstration

Explain the observation boundary and the half-cent markout example in `COMPLETE_PROJECT_GUIDE.md`. Show the two experimental strategies and persistent-liquidity setting in the laboratory, then show attribution reconciliation and censoring in the dashboard. Open the validation decision and explain why control was retained despite positive paired P&L. Finish with the synthetic-market assumptions, identity-retention growth and missing official tournament adapter. The final seed split remains unused.

## Phase III closing defense

The historical Phase II outcome remains RETAIN_CONTROL. Under the separately predeclared Phase III protocol, ADAPTIVE_V2 was promoted relative to ADAPTIVE_CONTROL after one held-out run. Its absolute mean exogenous P&L is −4,870.72 cents/run, with a negative 95% confidence interval, so do not call it absolutely profitable. The paired advantage is +9,147.19 cents/run, CI +9,034.00 to +9,263.06; more than 70% is concentrated in TRENDING, limiting generalization.

A positive portfolio result can come from inventory carry or directional exposure rather than profitable quote placement. Public markouts and synthetic exogenous outcomes are separate. The original Phase II gate stayed unchanged to avoid post-hoc criteria changes; fresh Phase III seeds and separately frozen gates were used for the new experiment. Risk admission checks reservations at submission, not a continuously updated marked-notional bound. Exact execution-id deduplication is retained because arbitrary TTL eviction could admit delayed duplicate reports.

The final evidence and source references are in `results/phase3/final/decision.json`, `results/phase3/validation/selection-decision.json`, `docs/PHASE3_EVIDENCE_INDEX.md` and `docs/PHASE3_VERIFICATION.md`. Owner mastery and personal review are not certified by agent runs.
