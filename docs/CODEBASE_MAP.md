# Codebase map

> Phase II continuation: see [continuation guide](PHASE2_CONTINUATION.md), [task tracker](PHASE2_TASK_TRACKER.md) and [verification](PHASE2_VERIFICATION.md) for newer implementation and evidence. Earlier measurements below retain their original scope.

All source paths are relative to the repository. Start with the ownership boundary, then inspect methods from IMPLEMENTATION_WALKTHROUGH.

| Package | Responsibility | Files |
|---|---|---|
| domain | Validated identities, sides, checked money and executions | [Execution](../src/main/java/com/marketmaker/domain/Execution.java), [Money](../src/main/java/com/marketmaker/domain/Money.java), [Order](../src/main/java/com/marketmaker/domain/Order.java), [Side](../src/main/java/com/marketmaker/domain/Side.java) |
| orderbook | Price/FIFO matching, amend/cancel/expiry, tick/lot and book invariants | [OrderBook](../src/main/java/com/marketmaker/orderbook/OrderBook.java) |
| matching | Local exchange implementation | [MatchingEngine](../src/main/java/com/marketmaker/matching/MatchingEngine.java) |
| accounting | Funded long-only average-cost ledger | [Ledger](../src/main/java/com/marketmaker/accounting/Ledger.java) |
| risk | Independent reservations, limits and circuit breaker | [RiskManager](../src/main/java/com/marketmaker/risk/RiskManager.java) |
| execution | Owned execution validation and idempotent settlement | [FillProcessor](../src/main/java/com/marketmaker/execution/FillProcessor.java) |
| strategy | Public observations, quote formulas/options/parameters | [MarketMakingStrategy](../src/main/java/com/marketmaker/strategy/MarketMakingStrategy.java), [PublicMarket](../src/main/java/com/marketmaker/strategy/PublicMarket.java), [Quote](../src/main/java/com/marketmaker/strategy/Quote.java), [Strategies](../src/main/java/com/marketmaker/strategy/Strategies.java), [StrategyOptions](../src/main/java/com/marketmaker/strategy/StrategyOptions.java), [StrategyParameters](../src/main/java/com/marketmaker/strategy/StrategyParameters.java) |
| simulation | Deterministic event loop, immutable views and result summary | [AuditEvent](../src/main/java/com/marketmaker/simulation/AuditEvent.java), [DepthLevel](../src/main/java/com/marketmaker/simulation/DepthLevel.java), [OrderView](../src/main/java/com/marketmaker/simulation/OrderView.java), [SimulationConfig](../src/main/java/com/marketmaker/simulation/SimulationConfig.java), [SimulationResult](../src/main/java/com/marketmaker/simulation/SimulationResult.java), [Simulator](../src/main/java/com/marketmaker/simulation/Simulator.java), [Snapshot](../src/main/java/com/marketmaker/simulation/Snapshot.java), [TradeView](../src/main/java/com/marketmaker/simulation/TradeView.java) |
| adversarial | Configurable opponent policies and mixtures | [OpponentConfig](../src/main/java/com/marketmaker/adversarial/OpponentConfig.java), [OpponentModel](../src/main/java/com/marketmaker/adversarial/OpponentModel.java) |
| analytics | Online moments, public toxicity evidence and matured markouts | [MarkoutTracker](../src/main/java/com/marketmaker/analytics/MarkoutTracker.java), [OnlineStatistics](../src/main/java/com/marketmaker/analytics/OnlineStatistics.java), [ToxicityMonitor](../src/main/java/com/marketmaker/analytics/ToxicityMonitor.java) |
| events | Bounded monotonically sequenced audit journal | [EventJournal](../src/main/java/com/marketmaker/events/EventJournal.java) |
| adapter | Replaceable exchange interface | [ExchangeAdapter](../src/main/java/com/marketmaker/adapter/ExchangeAdapter.java) |
| api | External DTOs, one-owner live runs, REST/SSE | [DashboardState](../src/main/java/com/marketmaker/api/DashboardState.java), [RunRequest](../src/main/java/com/marketmaker/api/RunRequest.java), [SimulationController](../src/main/java/com/marketmaker/api/SimulationController.java), [SimulationService](../src/main/java/com/marketmaker/api/SimulationService.java) |
| application | Headless CLI and optional Spring entrypoint | [EvaluationCli](../src/main/java/com/marketmaker/application/EvaluationCli.java), [ServerApplication](../src/main/java/com/marketmaker/application/ServerApplication.java) |

`src/test/java` mirrors core packages with unit, property and API tests. `tests/integration` contains executable HTTP/proxy tests; `tests/scenarios` checks separate-process replay. `benchmarks/src` holds JMH operations. `configs` preserves sample and disjoint seed splits. `results` preserves actual machine-readable outputs/charts; `scripts` validates submission, charts results and configures the local toolchain.

Dashboard source: `dashboard/app/page.tsx` owns seven view states and API interactions; `globals.css` defines terminal layout/tokens/responsiveness; `lib/types.ts` defines external types and money/net-PnL/percentage formatting; `next.config.ts` proxies API and disables stream-buffering compression. `dashboard/tests` covers formatting and browser flows. Page code is currently concentrated in one large view module; splitting stable panels into components is a maintainability opportunity, not an implemented refactor.

Build: pom/mvnw/.mvn pin Java/Maven/dependencies; Makefile exposes reproducible entry points; Dockerfile builds/tests engine; dashboard.Dockerfile builds frontend with internal engine URL; compose binds local ports; SHA-pinned Actions CI runs Java/frontend checks. ADRs record scope decisions. No generated node_modules, target, JFR or credentials are committed.

## Phase II foundation

Phase II adds simulation.ReferencePrice and MarketObservation, and analytics.PnlAttributionTracker, AttributionSnapshot and FillAttribution. See PHASE2_IMPLEMENTATION_REPORT for changed call paths.

## Phase II completion source map

- `strategy/QuoteDecision.java`, `QuoteIntentStrategy.java` and `CandidateQuoteRules.java` preserve the four-field order intention and report the rule responsible for each candidate-side omission.
- `analytics/EconomicMarkoutTracker.java` handles fixed-horizon eligibility and censoring; `QuoteOutcomeTracker.java` records admitted, filled and unfilled order outcomes.
- `simulation/MarketModelOptions.java` and `Simulator.java` implement persistent liquidity and separately configurable competing-maker placement and cancellation delay. `PhaseTwoMarketTest` verifies delay timing and queue behavior.
- `application/ExperimentCli.java` validates split seeds, freezes and the one-use final-evaluation claim. `ExperimentSeedTest` verifies rejection of incomplete gates and repeated claims.
- `scripts/run_phase2.py`, `run_competitor_latency.py`, `estimator_diagnostics.py` and `audit_phase2_results.py` generate and independently check versioned results. `benchmarks/RetainedHeapProbe.java` measures whole used heap after a requested GC while the simulator remains reachable.
- `dashboard/components/PhaseTwoPanels.tsx` displays exact attribution, quote reasons, estimator evidence, saved comparisons and process scaling. The `phase2-completion` browser tests exercise local and container workflows.
