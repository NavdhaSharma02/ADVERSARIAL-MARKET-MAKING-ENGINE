# Delivery report

> Phase II continuation: see [continuation guide](PHASE2_CONTINUATION.md), [task tracker](PHASE2_TASK_TRACKER.md) and [verification](PHASE2_VERIFICATION.md) for newer implementation and evidence. Earlier measurements below retain their original scope.

> This delivery report is an earlier checkpoint record. Current correction results and release readiness are summarized in `FINAL_DELIVERY_REPORT.md`; the earlier financial and performance tables are not current-release measurements.

The verified local implementation is committed in AMME. This report is a companion to README, ASSESSMENT_REQUIREMENTS and FINAL_AUDIT; the final documentation commit SHA is supplied separately in the delivery message. The reviewed implementation checkpoint is15bf9fc590eeaf44b69b153f0ebffb3ae4c2ed67. No remote push or official submission is performed.

## Project and implementation

Java21 deterministic finite FIFO matching, long-only funded average-cost ledger, independent reserved-capital risk, five quoting policies, nine market regimes, seven required opposing roles plus two defensive extras, public toxicity evidence and offline ten-step markouts. Spring REST/SSE and a Next/React/TypeScript terminal provide seven real views, config/opponent/parameter controls, comparisons, export and replay. Original source is MIT; dependencies retain their licenses.

Architecture: public events→estimators→quote intentions→modeled latency→independent risk→exchange→idempotent fills→ledger→per-step invariants→immutable metrics. Core packages use JDK only; server/UI remain optional. One writer owns each financial run. Package modularity replaces JPMS; no database, queue platform or paid service is required. ADRs explain integer money, single ownership, reuse and streaming trade-offs.

## Verified evidence

43 Java methods,690 generated property checks,0 Java failures/errors/skips;3 frontend regressions; TypeScript/production build; four-JVM explicit-mixture replay; profiled/unprofiled financial parity; all279 scenario/six scale reconciliation checks; complete two-fork/ten-sample JMH operations. Docker image builds/start/health, actual HTTP/SSE, idle gzip startup and full browser workflows pass. Axe finds0 violations across seven views; manual screen-reader and prior visual baselines are unperformed.

Final frozen-source timing:36.08s cold Maven distribution/artifact cache,7.33s warm. Earlier77.83s/16.77s are retained, not discarded. Java21/make/curl/unzip/network installation prerequisites are stated separately; frontend/container downloads are not included in the core timing. Both observed cold experiments meet180s. Actual commands/exit codes/durations are in results/verification.json and build-timings.json.

## Financial results

Five seeds × nine regimes per strategy; major currency units after modeled fees:

| Strategy | Mean net | Sample SD | Mean excess vs funded buy-and-hold |
|---|---:|---:|---:|
| FIXED | +8.58 |85.97 |−92.39 |
| INVENTORY |+7.13 |81.41 |−93.85 |
| VOLATILITY |+11.81 |101.33 |−89.15 |
| AVELLANEDA |+10.72 |89.85 |−90.24 |
| ADAPTIVE |+45.78 |128.11 |−55.19 |

All mean buy-and-hold excess values are negative. The sample seed42 loses25.83. Positive adaptive aggregate mean does not establish market-making alpha or real/tournament profitability. Paired seed-block uncertainty, regimes, adverse cases, costs, markout censoring, detection counts and feature/opponent ablations are preserved in raw results and BENCHMARKS. Training/validation/evaluation seeds are separate; calibration trials never retune on final evaluation seeds.

## Systems results

- 2,000 configured steps,3 seeds: median 64,712 steps/s, median run p99 26.510μs.
- 20,000 configured steps,3 seeds: median 56,517 steps/s, median run p99 32.822μs.
- JMH completeSimulation: 1115.503±32.384μs/operation; construction/allocation included.
- JMH fifoMatch: 0.402±0.008μs/operation; construction/allocation included.
- JMH ledgerRoundTrip: 0.071±0.002μs/operation; construction/allocation included.
- Filled100,000-step stress: 29,664 owned fills, 1,140,012 submissions, 1.855s; observed after-run heap 298.60MiB.

These rates are shared-host observations, not hard latency bounds. Steps, submissions, component operations and virtual latency differ. Heap-after-run is not peak/retained heap. JFR sample counts/weights and current-thread allocation/GC/CPU observations are preserved. Tenfold run length is not tenfold live order arrival capacity. Historical identity maps grow with activity; no unlimited-duration claim.

## Bugs and decisions

Independent review reproduced sell settlement/depth overflow, repeated volatility decay and unstable mixture serialization. Parent corrected undefined ratio0, UI fees/drawdown units, fractional JSON coercion, emergency cancellation, gzip-buffered idle SSE and Docker COPY dependency overwrite. Each has actual evidence/regressions in AI_ASSISTANCE_LOG; candidate personal review is not asserted. Chosen integer cents, finite queues, one owner and simple statistical models favor correctness/replay. Specialized queues and distributed infrastructure were rejected without workload justification.

## Dashboard and commands

The Compose stack is running at http://localhost:3000, API localhost:8080. Screenshots in docs/screenshots are actual container-backed observations. Views: overview, live market, laboratory, adversarial intelligence, risk, analytics and audit/replay. Analytics distinguishes saved host benchmark data from live trading metrics.

`make run`, `make test`, `make benchmark`, `make jmh`, `make profile`, `make charts`, `make server`, `make dashboard`, `make demo`, `make clean`; full-stack `docker compose up --build`, shutdown `docker compose down`. Exact system/browser prerequisites and commands are in TESTING/DEPLOYMENT. The formerly documented `make verify-release` command is retired because its verifier used stale counts and could overwrite frozen evidence. Current release checks are listed in `docs/RELEASE_CLOSURE_VERIFICATION.md` and run as explicit commands.

## Compliance and external checklist

Required root structure, pinned reproducible Linux/container builds, empirical invariants, out-of-sample/adversarial evaluation, eight exact PDF submission sections and600-word report are present. Full requirement-by-requirement classifications are in ASSESSMENT_REQUIREMENTS. Open external actions: confirm the calendar Sunday17:00 IST, candidate/reviewer repository access, official tournament specifications and frozen-SHA convention. Official adapter compatibility, remote CI execution, real-data calibration and durable recovery remain unverified/unimplemented. Do not push after the confirmed cutoff or claim the embedded reviewed base is the final frozen commit.

Candidate: Navdha Sharma; VIT Vellore;23BCT0133; Problem 3. Repository URL is the configured origin under NavdhaSharma02. The commit author and committer identities in repository history were corrected to Navdha Sharma while preserving the prior timestamps, tree contents, parent topology, and messages. Rewritten `main` is `e14e678f77890861cf8872a3e83d365e5d0f9703`; GitHub `main` was updated. AI-assisted work remains disclosed in `docs/AI_ASSISTANCE_LOG.md`.

## Learning roadmap

Follow COMPLETE_PROJECT_GUIDE's thirteen-step route. Begin MARKET_MAKING_FROM_SCRATCH→OrderBook; FINANCIAL_MATHEMATICS/RISK_MANAGEMENT→Ledger/FillProcessor/RiskManager; STRATEGY_DESIGN→Strategies/PublicMarket; ADVERSARIAL_DEFENSE→ToxicityMonitor/MarkoutTracker/OpponentModel; ARCHITECTURE/IMPLEMENTATION_WALKTHROUGH→Simulator; TESTING/INVARIANTS/BENCHMARKS→tests/JMH; API_REFERENCE/DASHBOARD→SimulationService/React views. Finish ADRs/KNOWN_LIMITATIONS, INTERVIEW_PREPARATION and TECHNICAL_DEFENSE, then personalize RESUME_PROJECT only with personally understood reproducible claims.

## Phase II foundation

Phase II foundation results and limitations are in PHASE2_HANDOFF and PHASE2_EXPERIMENT_RESULTS. The Phase I measurements above remain historical.

Fresh Phase II check results are in [PHASE2_VERIFICATION](PHASE2_VERIFICATION.md). The planned candidate selection and dashboard extensions remain open.

## Phase II continuation delivery

The continuation adds reference eligibility, exact-horizon censoring, per-side intentions, persistent-liquidity and queue-refresh models, two experimental candidates, protected seed plans, quantitative dashboard panels and repeatable analyses. Corrected validation retained control after both candidates failed the public execution-contribution floor. The final seed split remains untouched. Core tests, browser workflows, isolated one-command runs, container startup, JMH and JFR have been executed. The independent artifact audit checked 27,841 rows without reconciliation or checksum errors. See `FINAL_AUDIT.md` for remaining partial items, and `PHASE2_VERIFICATION.md` for evidence locations.

## Completion evidence

The final simulation source checkpoint adds explicit quote-side decision reasons, separate competing-maker placement/cancellation delay, market-model controls, a symmetric-defense comparator and a one-use final-evaluation guard. The core test run has 75 tests with zero failures, errors or skips. The 1,620-row validation replay matches earlier financial summaries after normalizing added diagnostic fields. Both candidates failed the public execution-contribution gate, so control remains selected and final seeds are reserved.

The final cold `make run` took 78.03 seconds with empty Maven distribution and artifact caches, and the warm run took 22.84 seconds. Java 21 and build tools were preinstalled. A predecessor that included the full suite took 181.00 seconds under shared-host contention. The full suite remains available through `make test`.

A 100,000-step refresh-model run retained 1,165,234 order IDs, completed 2,762 owned fills and latched its circuit breaker. Peak RSS was 483,416 KiB with a 512 MiB heap cap. The requested-GC heap and snapshot-overhead probes, JMH forks, JFR recording, arrival and competitor-delay experiments are under `results/phase2/completion`. The last-source JMH run had high shared-host variability and is not a controlled speedup comparison.

A rebuilt Docker stack, candidate controls and quote reasons were exercised through the browser. A short direct SSE test held 16 consumers unread, received HTTP 429 for a seventeenth and observed unchanged financial results. The official tournament protocol, calendar date of the stated Sunday cutoff, reviewer access and manual screen-reader review remain external or unperformed. The final submission commit SHA must be supplied separately from `SUBMISSION.md`.

## Current Phase III closure

This file retains its prior Phase I/II delivery record as historical context. The current local state is in `PHASE3_HANDOFF.md`, `PHASE3_VERIFICATION.md` and `FINAL_DELIVERY_REPORT.md`. A separate prospective Phase III experiment selected ADAPTIVE_V2 relative to control, but negative absolute exogenous P&L remains; do not substitute those figures for the earlier Phase II `RETAIN_CONTROL` results. The latest evidence index identifies exact source revisions and artifacts.
