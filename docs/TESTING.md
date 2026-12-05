# Testing and reproduction

> Phase II continuation: see [continuation guide](PHASE2_CONTINUATION.md), [task tracker](PHASE2_TASK_TRACKER.md) and [verification](PHASE2_VERIFICATION.md) for newer implementation and evidence. Earlier measurements below retain their original scope.

Run `make test` for Java unit/property/API tests plus submission shape/word count. `make run` checks simulation invariants and deterministic replay; it does not run the full Java test suite. Tests are JUnit5 and jqwik, with pinned versions through pom. Maven reports live in target/surefire-reports; results/verification.json captures the historical Phase I checks; results/phase2/completion/verification.json records current completion checks. CI configuration is checked in, but a remote Actions run is not claimed without remote execution.

## Layers and independent expectations
- OrderBookTest: maker-price FIFO, partial/multiple fills, cancellation, expiry, duplicate IDs, self-trade prevention including a fill-before-own-order case, amendment priority/invalid replacement preservation, configurable tick/lot, aggregate overflow and backward-clock rejection.
- LedgerTest: explicit cash/inventory/fee arithmetic, average cost, complete residual allocation, duplicate/conflicting reports, atomic overflow failure and exact P&L identity.
- RiskManagerTest: outstanding worst-case buys/sells, split-fill fee reserves, stale/rate/circuit checks, notional caps and unrepresentable passive sell proceeds.
- FillProcessorTest: owned-side mapping, reservation bounds, overfill/duplicate/conflicting executions and accounting coordination.
- StrategiesTest: public weighted-touch numerical example, parameter validation, directional quote effects and configured fixed-spread example.
- AnalyticsTest: zero-variance ratio is null; future markout matures only at declared horizon; censored fills remain missing; jump-only data does not imply toxicity.
- SimulatorTest: seed replay, scenario/risk behavior, bounded output, once-per-step volatility clock, stop/cancel/reconciliation.
- SimulationApiTest: REST through actual engine/ledger to publication, pause/virtual-time stability, resume/stop/replay/comparison/export, malformed/fractional/unknown input rejection. Server uses a random local test port.

CorePropertiesTest runs300 accounting cases,250 FIFO size cases and40 seeded stressed simulations. StatefulBookPropertiesTest adds100 generated sequences up to80 operations: submit, cancel, expiry, partial market fill, duplicate ID and invalid quantity. A separate simple linear FIFO oracle establishes expected maker sequence/quantity, rather than restating the TreeMap implementation. Assertions follow every transition. Fixed jqwik seeds are printed in reports and reproducible; failure shrinking provides a smaller counterexample. They are not exhaustive proofs and fixed generation seeds are not financial calibration seeds.

## Executable system checks
With API and dashboard running: `python3 tests/integration/http_smoke.py` checks actual REST/SSE/replay/five-strategy flow; `python3 tests/integration/stream_proxy.py` guards idle gzip proxy streaming. `tests/scenarios/cross_process_replay.py` uses target/classpath.txt and four independent JVMs to compare explicit nine-opponent summaries. Build the classpath with the Maven dependency plugin first (make profile/jmh creates it; see Makefile). Exact configuration and financial comparisons exclude wall-clock benchmark metadata.

From dashboard: `npm test` checks fee-aware net P&L, money/percentage units and absent values. `npm run typecheck` and `npm run build` validate types/production output. `node tests/browser-qa.mjs` with an installed Playwright Chromium tests seven views, configuration/validation, opponent/gamma delivery, pause/resume/stop/replay, comparison, audit slider/search, JSON download, responsive375/768 layouts, error state and axe checks. Use `npx playwright install chromium` once or set PLAYWRIGHT_CHROMIUM_EXECUTABLE_PATH to an existing compatible binary. Browser output includes actual screenshots and limitations; no previous screenshot baseline exists, so visual regression is INCONCLUSIVE. Automated axe cannot replace keyboard/screen-reader/manual review.

## Reproducing a genuine bug
The original OnlineStatistics returned0 for a zero-variance Sharpe-like ratio. AnalyticsTest now expects null. The audit's overflow sell had cash Long.MAX_VALUE−100, inventory1 cost100 and a proposed sell101; admission now rejects before matching. Aggregate-depth regression submits MAX_VALUE atprice1 then another unit at the same price and asserts rejection with old depth intact. Volatility regression holds a constant midpoint and expects sqrt(.94), not.94, after one step. AI_ASSISTANCE_LOG records these and the UI/SSE errors with diagnoses.

No real accounts, external prices or private tournament data are used. Supported local passive-order settlement is the risk assumption; a remote adapter requires additional delayed/recovery tests. Final audit records remaining gaps rather than interpreting passing tests as formal proof.

`make verify-release` is retired. Its former script embedded stale test counts and could overwrite historical evidence. Use the exact commands and scoped evidence in `docs/RELEASE_CLOSURE_VERIFICATION.md`; run each procedure explicitly. Browser QA requires installed dashboard dependencies and Playwright Chromium. The three-minute assessment limit applies to the deterministic core sample `make run`, not the optional verification suite.

## Phase II foundation

The historical three frontend regression tests passed. Phase II adds expiry regressions that failed on Phase I, half-cent observation and markout tests, mark-driven notional admission checks, and exact attribution examples and generated cases.

## Continuation tests

The corrected scheduler regression run reported 68 Surefire tests with no failures, errors or skips. Targeted tests cover delayed observations, multiple fills sharing a pre-match reference, exact half-cent outcomes, invalid and terminal censoring, and strategy and queue behavior. The seven-view browser report and candidate-specific browser report are stored under `results/phase2/continuation`. The latter checks that candidate and persistent-market selections reach a completed engine run.

`make run` compiles production classes and runs the sample twice. Each simulation step verifies book, ledger, attribution and risk invariants, and the two complete results must match. Run `make test` separately for the complete unit, property and integration suite.

The completion suite adds checks that configured competing-maker placements and cancellations respect their own virtual delays, that invalid latency and arrival settings are rejected, that candidate quote-omission reasons match the actual rule, and that final-seed claims require every validation gate and cannot be repeated. `tests/integration/stream_backpressure.py` compares a baseline run with a run under 16 unread direct SSE consumers and checks the seventeenth receives HTTP 429. Its short-run timings do not establish sustained production capacity.
