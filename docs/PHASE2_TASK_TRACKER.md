# Phase II task tracker

Source checkpoint for the completed continuation: R3 `c51cb9e0e3d35ea368f568b53a88559a9b7c79ae` (simulation implementation checkpoint `4ad092446c52366d32926389a7c2441a603e77c5`). Supporting run evidence may be preserved as untracked raw files under `results/phase2`; the compact summaries and validation rows in the Phase III evidence index are committed. “PASS” means the implementation/test scope below passed, not that a strategy is profitable in real markets.

| Task | Status | Supporting implementation and test/result evidence | Source checkpoint | Remaining limitation |
|---|---|---|---|---|
| II-00 Baseline preservation | PASS | `docs/PHASE2_BASELINE.md`; `results/phase2/baseline/manifest.json`, `sample.json` | `c51cb9e` | Historical baseline values remain immutable. |
| II-01 Defect reproduction | PASS | `docs/PHASE2_DEFECT_REGISTER.md`; baseline amendment reproduction log | `c51cb9e` | Defects and superseded observations are documented as historical. |
| II-02 Reference eligibility/observations | PASS | `ReferencePrice`, `MarketObservation`, `EconomicMarkoutTracker`; `SimulatorTest`, `EconomicMarkoutTrackerTest`; targeted continuation logs | `c51cb9e` | Exact-horizon marks can be censored; synthetic references do not represent real fair value. |
| II-03 Lifecycle/risk contract | PASS | `OrderBook`, `RiskManager`; `OrderBookTest`, `RiskManagerTest`; full completion verification | `c51cb9e` | Local passive settlement assumptions; no venue-specific async settlement. |
| II-04 Exact P&L attribution | PASS | `PnlAttributionTracker`, `AttributionSnapshot`, `FillAttribution`; attribution tests and `results/phase2/attribution-summary.json` | `c51cb9e` | Exogenous reference is synthetic and not settlement authority. |
| II-05 Independent controls/quote intents | PASS | `StrategyOptions`, `QuoteIntent`, `QuoteIntentStrategy`; `QuoteIntentTest`; checkpoint B regression log | `c51cb9e` | Only configured local strategy features are exposed. |
| II-06 Economic toxicity/quote outcomes | PASS | `EconomicMarkoutTracker`, `QuoteOutcomeTracker`; economic-markout tests and saved Phase II ablations | `c51cb9e` | Estimated outcomes are local model diagnostics, not calibrated real-world probabilities. |
| II-07 Persistent liquidity | PASS | `PersistentLiquidityPolicy`; `SimulatorTest`; persistent-market validation/stress artifacts | `c51cb9e` | Queue survival and replenishment remain stylized synthetic assumptions. |
| II-08 Queue-preserving refresh | PASS | Simulator order amendments and `OrderBook` FIFO rules; amendment/queue regression tests | `c51cb9e` | New quantity does not inherit old priority; only simulator-defined refresh semantics apply. |
| II-09 ADAPTIVE_V2 | PASS | `AdaptiveV2Strategy`, `AdaptiveV2Parameters`; strategy regressions; validation/configuration artifacts | `c51cb9e` | Candidate failed the frozen absolute public execution-contribution promotion floor. |
| II-10 ADAPTIVE_SIDE_AWARE | PASS | `AdaptiveSideAwareStrategy`, `EconomicMarkoutTracker`; strategy/causal-label tests; validation artifacts | `c51cb9e` | Candidate failed the same predeclared promotion floor. |
| II-11 Experiment framework/seed protection | PASS | `ExperimentRunner`, `ExperimentSpec`; `ExperimentSeedTest`; frozen run manifests and checks | `c51cb9e` | Final split intentionally remains untouched. |
| II-12 Screening/training | PASS | Experiment CLI and frozen parameter manifests; screening/training decisions and raw run records | `4ad0924` included in R3 | Development outputs are synthetic and training is not proof of generalization. |
| II-13 Validation/candidate freeze | PASS — control retained | `selection-decision.json`, `aggregate.json`, `paired-differences.csv`; R3 validation and independent replay/audit | `c51cb9e` | Both candidates fail absolute public execution income floor; gate limitation is documented, not retroactively changed. |
| II-14 Held-out final evaluation | CONDITIONALLY_WITHHELD | Phase II `selection-decision.json` records no candidate selected and `finalAccessed=false` | `c51cb9e` | No Phase II candidate qualified; the Phase II final was withheld. A later distinct Phase III protocol used numeric seeds `30001–30100`; see Phase III records. |
| II-15 Scalability/systems | PASS | `SimulationBenchmark`, process measurements, JMH/JFR summaries, duration and arrival-intensity artifacts | `c51cb9e` | Synthetic/shared-host measurements; history/dedup identities grow with run activity. |
| II-16 Quantitative dashboard | PASS | `dashboard/components/PhaseTwoPanels.tsx`; `dashboard/tests/browser-qa.mjs`; saved validation browser QA/screenshots | `c51cb9e` | Local simulator only; no official leaderboard or tournament service. |
| II-17 Documentation renewal | PASS | Phase II strategy, experiment, verification, architecture and teaching docs; source/evidence links | `c51cb9e` | Some older files are checkpoint-specific and link forward to newer status. |
| II-18 Final Phase II verification | PASS | `results/phase2/completion/verification.json`; archived Maven, browser, Docker and measurement logs | `c51cb9e` | PASS applies to the R3 scope; later Phase III source changes require their own verification. |
| II-19 Review packages | PASS | R3 package verification; R3 ZIP checksums in `results/phase3/baseline-manifest.json` | `c51cb9e` | PASS applies to the R3 package; separate Phase III packages are built after final experiment/review. |

II-04A fixtures and II-05 through II-11 targeted regressions are recorded in `results/phase2/continuation/checkpoint-b-r2.log` and associated task logs. The R3 completion run reports 75 Java tests (0 failures/errors/skips), and the final validation replays matched 1,620 configurations. Do not use the older root `results/verification.json` count as the latest test count.

## Current evidence navigation

Use the [Phase III evidence index](PHASE3_EVIDENCE_INDEX.md) for R3 configurations, the exact `RETAIN_CONTROL` decision, validation aggregates and losslessly compressed raw validation rows. The authoritative machine-readable Phase II tracker is `results/phase2/task-status.json`; it is synchronized to this table. Historical final evaluation status is `CONDITIONALLY_WITHHELD`, not an omitted or successful run.
