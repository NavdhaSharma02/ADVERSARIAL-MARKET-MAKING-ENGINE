# AI assistance audit log

## Tool and responsibility disclosure
Development is AI-assisted through Codex in T3 Code, model gpt-6.1-sol, medium reasoning effort. Roles include requirements analysis, implementation, research, testing and documentation. Delegated AI work must be integrated and checked; AI execution is not evidence that Aayush personally reviewed or understands code. User review and study remain necessary.

## 2026-12-04 — Initial analysis
The AI extracted the supplied PDF, inspected repository and toolchain, and created the requirement matrix. No financial results have been generated. The initial repository had no implementation. No flawed AI logic has yet been identified; a genuine independent code review will be performed and actual findings recorded, rather than manufacturing an incident.

## Implemented work and independent review
Codex/T3 delegated isolated implementation of the Java core, connected Next dashboard and primary-source research, with requested/inherited model gpt-6.1-sol. A separate read-only AI review examined the integrated core. The parent integrated, reproduced findings, corrected code and executed the checks. No user-performed review is asserted. No remote push or live account was used.

| Genuine issue | Evidence and technical diagnosis | Correction and regression |
|---|---|---|
| Extreme passive sell overflow | Reviewer executed cash=Long.MAX_VALUE−100, inventory1, cost100, sell101. Risk accepted; book filled; Ledger atomically rejected overflow, leaving cross-component disagreement. | Reject representability of aggregate passive sell proceeds at reservation before matching. RiskManagerTest.unrepresentablePassiveSellSettlementIsRejectedBeforeMatching. Scope is local passive maker settlement; remote/generic aggressive settlement needs additional preflight. |
| Aggregate depth overflow | Individually valid bids price1 qtyMAX_VALUE then qty1 were accepted; verify passed but depth() threw ArithmeticException. | Check aggregate resting level quantity before mutation, including amend preflight. OrderBookTest.aggregateQuantityOverflowRejectsWithoutMutation. |
| Volatility observation clock | With fixed midpoint, sigma1 became.94 after one step because two reads decayed variance twice; expected sqrt(.94). Spoof observations added further updates. | Book observation no longer advances estimates; once-per-step final midpoint EWMA. SimulatorTest.unchangedMidVolatilityDecaysOncePerVirtualStep. |
| Mixture summary nondeterminism | Reviewer ran separate JVMs; Map.copyOf iteration order changed weights.toString despite identical trading. | Canonical enum-ordered map and structured serialization; four independent JVM explicit-mixture comparison in tests/scenarios/cross_process_replay.py. |
| Undefined ratio represented as0 | Parent read OnlineStatistics.sharpe and confirmed zero standard deviation returned a numeric0 despite undefined ratio. | Return null for fewer than2 or zero-variance samples. AnalyticsTest.undefinedSharpeIsNullRatherThanFakeZero. |
| UI financial units | Integration source review found totalPnl=realized+unrealized omitted fees; drawdown fraction passed to cents formatter. | netPnl subtracts fees; percent formats drawdown. Three Node regressions and browser equity-P&L check. |
| Idle SSE gzip buffering | A direct API smoke passed but fresh idle browser never connected. Proxy request with Accept-Encoding:gzip returned Content-Encoding:gzip and only10 header bytes/2s; direct API returned2232 bytes. This was observed, not invented. | Next compress:false. tests/integration/stream_proxy.py requires event within2s for gzip-requesting client; full browser idle-startup test. Current Context7 docs served when exact16.5 documentation unavailable; actual pinned runtime tested. |
| Container COPY overwrote dependencies | Docker npm ci passed, then npm build reported next:not found. Frontend context lacked its own .dockerignore, so local node_modules symlink overwrote installed container dependencies. | dashboard/.dockerignore excludes node_modules/.next; actual rebuilt images tested. Root .dockerignore does not govern a separate build context. |
| Fractional JSON integer coercion | Jackson's default coercion can truncate fractional integer fields; reviewing the external DTO exposed this input ambiguity. | Disable ACCEPT_FLOAT_AS_INT and reject unknown properties; API regression sends fractional duration and misspelled field. |
| Accessibility | Actual axe runs reported low-contrast small labels and a scrollable table without keyboard focus. | Increase muted-label contrast, remove nav-index opacity reduction, make table scroll regions focusable. Browser report records retest, not blanket accessibility certification. |

## Other real debugging activity
Adding known fee/latency/depth buffers invalidated a prior test assumption that disabled adaptive defense must exactly equal AS. The observed failure was bid9998/ask10002 versus9997/10003. Updated the test to check the intended preserved base buffers and independently tested weighted-touch behavior; no passing claim was made while it failed. Browser harness corrections included waiting for React state, choosing a non-exact wrapped select label, and using an explicit browser context required by axe. These were harness assumptions, not fabricated product failures.

Initial disk scarcity caused a real Docker download failure; the first container attempt was not called successful. Task-specific temporary dependency paths were used. Later observed free disk allowed a rebuild. Exploratory overlapping JMH/profiling was discarded when one benchmark had only one raw-data fork; published results require complete two-fork data. No fabricated benchmark was substituted.

Final actual commands, counts and remaining limitations are in verification.json, BENCHMARKS, DASHBOARD and FINAL_AUDIT. Aayush should personally study/reproduce the fixes before claiming ownership in a defense.

## Phase II foundation

Phase II used Codex gpt-6.2-sol for implementation and verification. The first implementation combined JUnit and jqwik tests in a class; Surefire reported the jqwik method in the shared report instead of preserving both engine counts. Splitting the classes and running clean test produced separate reports. An exploratory profiling run overlapped a clean and lost its generated classpath. The repeat uses an isolated build tree.

## Phase II continuation

Codex performed the source changes, review and tests. A scheduler review found that randomly ordered flow could run before previously due acknowledgements, contrary to the intended sequence. The first pilot and screening plus interrupted training are preserved as superseded evidence. The event schedule was corrected before repeating the experiment. The corrected core run has 68 passing tests. The new dashboard initially used bigint literal syntax incompatible with the project's TypeScript target, which `tsc` identified. The display now uses `BigInt(...)`, preserving exact integer conversion. These are AI-discovered and AI-corrected issues, with no claim of owner verification.

The continuation's first isolated profiling command referenced `target/classpath.txt`, which that build had not generated. Java failed to load Jackson. The failure is recorded in `results/phase2/continuation/profile.log`; the retry uses the generated `target/jmh-classpath.txt`. This was an execution setup error, and the failed recording is not benchmark evidence.

The first expanded ablation failed its plan-equality verification. The newly introduced optional competitor latency fields were absent from input plans but serialized as null by Java. The failed attempt and error are preserved under `results/phase2/completion`; the plan generator now includes both fields explicitly. The 1,560-run rerun passed. This was detected and corrected by the AI, without claiming owner review.

A later review found the final-evaluation runner accepted a qualifying flag without checking all validation-gate fields and permitted repeated evaluation to different output paths. The runner now requires every recorded validation gate and atomically creates a one-use claim beside the freeze manifest. Tests check a missing-gate manifest is rejected before execution and that a second claim fails. The final split was not run. If a claimed run fails after claiming, the record remains consumed for review because partial final data may already have been observed.

While adding retained-identity measurements, compilation failed because the simulator refers to `ExchangeAdapter` rather than `OrderBook`. The adapter now exposes an optional diagnostic, with a local matching-engine implementation and a null default for other adapters. The regression run passed afterward. The failed compiler output is in `results/phase2/completion/java-tests-r4.log`.

The completion continuation was performed with Codex using the available GPT-6.1-terra runtime. It added configurable competing-maker latency and the symmetric-defense experiment, and ran validation replay, browser, Docker and performance checks recorded in the completion artifacts. No personal owner review is implied.

The first comparison of the two JFR benchmark runs incorrectly removed optional configuration fields from only the newer output, even though both outputs already contained them. That produced 279 apparent mismatches confined to `strategyOptions` and `marketModel`. The first comparison is preserved as `profile-financial-parity-first-attempt.json`. Correcting the comparator to remove only counters absent from the older output yielded 279 matching financial summaries.

The first full seven-view scan of the final container crashed its Chromium renderer while running axe on the analytics view. The first failure report and screenshots are retained. The retry opens a fresh page for each view to avoid accumulating renderer memory; its result is recorded separately. The crash is an observed browser-test failure, not a passing result.

## 2026-12-04 — Phase III closure continuation
The current closure agent inspected the exact R3 HEAD and working tree, preserved pre-existing untracked Phase II raw evidence, changed ordinary Makefile output paths to ignored `runs/`, created a Phase III baseline manifest and status tracker, and recorded partial verification. This work is AI-assisted; no owner review is asserted. The original Phase II public execution-contribution gate has a design limitation: an absolute total-income floor can reward higher participation while a separate volume floor already constrains participation. The gate was retained for the historical decision; changing criteria requires fresh predeclared validation, so Phase III validation was not run here. No new generated-code defect or debugging incident was identified in this continuation. A warm `make run` and submission checker were actually run; full release checks were not.
