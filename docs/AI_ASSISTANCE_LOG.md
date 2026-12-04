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

## 2026-12-04 — Phase III initial closure attempt (superseded by the 2026-12-05 continuation)
The closure agent inspected the R3 baseline and working tree, preserved pre-existing untracked Phase II raw evidence, changed ordinary Makefile output paths to ignored `runs/`, created a Phase III baseline manifest and status tracker, and recorded a partial verification. This work is AI-assisted; no owner review is asserted. The original Phase II public execution-contribution gate has a design limitation: an absolute total-income floor can reward higher participation while a separate volume floor already constrains participation. The gate was retained for the historical decision; changing criteria requires fresh predeclared validation. At that stage only a warm `make run` and submission checker had been run; the complete release checks were still pending.

## 2026-12-05 — Phase III release-verification continuation
The current Codex agent used repository shell execution, Docker 29.10.1 / Compose 5.8.1, the pinned Java 21 / Maven image build, Node 26.13.1 / npm 12.2.3, and Playwright 1.62.1 with axe-core. This run's model identifier was not exposed in the active runtime metadata, so none is guessed. The owner has not personally reviewed or verified these actions.

Actual observed test/setup failures and corrections:

| Observed issue | Evidence and diagnosis | Correction and verification |
|---|---|---|
| Initial Docker Compose engine build failed to resolve Spring Boot parent | `/tmp/amme-phase3-docker-build.log` records `Unknown host repo.maven.apache.org` inside the isolated container build. A host `curl` then returned HTTP 200, so the earlier conclusion that Maven Central was globally unreachable was too broad; the demonstrated blocker was builder DNS/network isolation. | `docker build --network=host` succeeded for engine and dashboard images. The Compose startup and browser test subsequently passed. No Dockerfile or dependency change was needed. |
| First manually networked dashboard browser pass could not connect to API | `results/phase3/docker-browser-qa-failure.json` records timeout waiting for `Engine connected`; container logs show `ENOTFOUND amme-phase3-engine`. The manual test container did not have the Compose service alias expected by the frontend build. | Added the `amme-phase3-engine` alias to the isolated test network. `/api/state` returned HTTP 200; the complete manual-container browser script then passed. A separate Compose-managed run also passed with its standard `engine` alias. |
| Unprivileged frontend typecheck could not write compiler state | `npm run typecheck` in the production dashboard image failed with `EACCES` for `/app/tsconfig.tsbuildinfo`; source compilation and production build had already succeeded. The image's source copy is root-owned and runtime uses the `node` user. | Reran the read-only check in a disposable container as root; it passed. Frontend tests passed as the default user. This did not change the production image or application source. |
| Timing utility path was assumed available | `/usr/bin/time` was absent, so that measurement command exited 127 before running Docker. | Replaced it with a Python monotonic timer for subsequent checks; no result from the failed command was reported as a measurement. |

The clean detached source checkout at `0233dff66f63478c89be4efbd8699a7552a352ef` ran `make run`, `make test` and `make benchmark` successfully. The sample took 4.153 seconds in that cache-warm environment; all 75 Java tests passed with zero failures/errors/skips, three frontend tests passed, and five historical artifact hashes matched the baseline manifest. The sample generated only ignored `runs/` outputs and the detached checkout stayed clean. The Docker Compose UI QA covered all seven views and the actual controls; automated axe reported zero violations, but manual screen-reader review remains unperformed. At the time of these checks no Phase III experiment or final-seed evaluation had occurred. The owner later confirmed timing was flexible and authorized the bounded Phase III experiment; it is to follow the Part A checkpoint and a frozen protocol. `results/phase3/verification.json` is the canonical command/status record for the checkpoint.

## Phase III closure and experiment (2026-12-05)

The current Codex execution performed the bounded Phase III work after the owner authorized it. This includes the distinct `ADAPTIVE_FIXED` implementation, balanced trend-direction experiment controls, protocol freezing, validation and one-shot held-out runners/analysis, dashboard integration, release checks and this documentation. Work was AI-assisted; no personal owner code review is asserted.

Actual defects/assumptions detected and corrected during this continuation:

- The first Phase III validation analyzer compared JSON without normalizing the Java primitive default `symmetricDefense:false`; exact-plan verification failed. Inputs/results were normalized consistently and the complete frozen plan subsequently verified. The gates and underlying run results were not changed.
- The first analyzer retry then raised `NameError` due to a missing `os` import. The import was added; the analysis passed on the unchanged frozen result data.
- The first Docker image build omitted the two compact experiment decision files required by the new dashboard test. The builder failed; `.dockerignore` and Dockerfile were narrowly adjusted to include only those JSON summaries, not the 190MB experiment runs. The next image build passed.
- Browser QA initially asserted an exact selector label, although the strategy label's accessible name included the listed options; it was then made substring-matching, which selected ten controls. Inspection showed the strategy `<select>` by its unique `ADAPTIVE_FIXED` option value; the test now locates that select and the complete run passed. No dashboard product behavior was changed by this fix.
- Initial QA targeted a port held by an existing service; a separate port was used. Earlier Compose bridge DNS failure for Maven Central is retained in logs; host-network Docker build passed. These are environment/integration findings, not financial results.
- The initial Bash timing attempt invoked unavailable `/usr/bin/time`; the sample was rerun with the shell's built-in timer and passed.

Validation analysis confirms only ADAPTIVE_V2 qualified. The frozen one-shot held-out decision is relative `PROMOTE`, while its absolute mean exogenous P&L confidence interval is below zero. TRENDING represents more than 70% of positive paired advantage; do not generalize beyond the declared synthetic matrix. The Phase II gate was retained for its historical decision. Its limitation was addressed prospectively with a new frozen Phase III protocol and fresh validation; criteria were not retroactively changed.

Independent high-level audit evidence and prior agent contributions are attributed in their earlier dated sections. The verified runner records are not evidence that the project owner personally performed those technical checks. Model identifiers are documented only where the execution record supplied them.
