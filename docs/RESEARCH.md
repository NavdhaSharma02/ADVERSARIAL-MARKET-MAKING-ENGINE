# Research and engineering decisions

Research snapshot: **4 December 2026**. This document records inspected primary evidence and design recommendations. It is not an implementation or performance report. The research branch began at `93e277717cdabfd9711a74559850ef0e9ced7918`; core, API, and UI work occurs separately. No application tests or benchmarks were run for this document. Read [the introductory tutorial](MARKET_MAKING_FROM_SCRATCH.md) before [the mathematical specification](FINANCIAL_MATHEMATICS.md).

## What the assessment actually asks

All four pages of the attached *Yubi Engineering Campus Challenge: Guidelines & Protocol* were read using `pdftotext -layout`. The supplied attachment is `ca3cf194-80ef-4e3c-8462-d41608eac820-cbfe6775-2866-4ead-b744-47db158c1c2d-pdf.pdf`; it is an assessment input, not a published research source.

Page 1 defines Problem 3 as an automated agent that quotes profitably while resisting adverse selection and toxic flow. It also describes a tournament and live final. Pages 2–4 require a prescribed repository layout, one-command sample execution within three minutes, pinned dependencies, invariant tests, adversarial generalization, an 800-word maximum `SUBMISSION.md`, empirical measurements, and an AI assistance audit. The stated cutoff is Sunday at 17:00 IST, but the PDF does not specify a calendar date. Do not infer one from this research date. Some illustrative problem identifiers in the submission examples do not match the five problem statements; identify the chosen task by its actual title and number.

**Missing from the complete attachment:** tournament API, event schema, instrument, lot/tick sizes, matching priority, starting balances, shorting/margin rules, fees/rebates, latency/cancellation semantics, evaluation datasets, and scoring formula. Therefore a local simulator can demonstrate reproducibility, accounting, risk handling, and conditional strategy behavior. It cannot establish tournament compatibility, real execution quality, or live profitability. An adapter and venue-specific validation remain necessary once those rules arrive.

## Evidence and retrieval limits

The AS journal PDF and Cont–Kukanov–Stoikov preprint PDF were downloaded and their extracted text inspected.[1][2] The original Stoikov micro-price SSRN landing page/abstract was accessible through web search, but direct full-paper retrieval failed; this audit does **not** claim to have read that full paper.[4] Instead, the author’s accessible slide PDF was downloaded and its framework inspected, together with the author’s notebook.[3][38] The Andersen–Bondarenko criticism PDF was accessible through the web tool; direct download returned HTTP 403.[5] These access distinctions matter: a secondary implementation is not substituted for a paper without disclosure.

External repositories were inspected through raw source at the commit hashes below, including build files and license text. These repositories are separate from the local codebase graph. Local Tier 2 graph status was confirmed; coverage for the three new documentation paths initially reported them missing. No structural claims about concurrently developed local code are made here.

## Market microstructure findings

A limit order book represents outstanding interest at discrete prices. A useful teaching venue uses price priority and FIFO within a price level, partial fills, cancellation by order ID, and maker-price execution. Those are **chosen simulator rules**, not facts supplied by the tournament. Queue position must affect fills: a touching quote is not automatically executed. A trade removes resting volume; a cancellation removes interest without a trade. Repricing should state whether time priority is lost. Deterministic ordering of an incoming cancellation versus a trade is part of the venue model.

Avellaneda–Stoikov (AS, 2008) supplies a reference inventory mechanism: a dealer with exponential utility facing a Brownian midpoint and distance-dependent Poisson arrivals shifts its reservation price with inventory and remaining risk horizon. The tractable approximate spread separates inventory-risk compensation from order-arrival sensitivity. It does not model a real FIFO queue, fees, finite capital, alpha signals, strategic competitors, or abrupt market jumps. Its published simulations are illustrations under its assumptions, not evidence that this project will make money.[1]

Cont–Kukanov–Stoikov define event-based OFI using additions/removals at the best quotes, including cancellations. Their empirical short-interval relationship is approximately linear between contemporaneous price changes and OFI, with impact slope related inversely to depth. This motivates testing an OFI feature; it does not prove that past OFI forecasts the next move or remains profitable after execution costs. A signed trade-volume ratio is not their OFI.[2]

Stoikov’s micro-price is an estimated future-midpoint adjustment conditional on book state. His slides distinguish it from the weighted midpoint; the latter is a cheap proxy, not the complete fitted Markov model. The author notebook constructs state-conditioned transition quantities and solves for adjustments. If the implementation uses only `(ask × bidDepth + bid × askDepth) / totalDepth`, label it **queue-weighted midpoint** or **micro-price proxy**. Sparse states, nonstationarity, and zero depth require explicit handling.[3][38]

Adverse selection should be assessed through signed future-price markouts as well as P&L. High imbalance may reflect informed trading, liquidity withdrawal, ordinary demand, or noisy classification. Andersen–Bondarenko dispute claims that VPIN gives incremental warning once current volume/volatility and trade-classification choices are controlled. This is a specific empirical criticism, not proof that every imbalance indicator is useless. A handcrafted toxicity score should be described as a heuristic risk signal, not a probability of informed trading.[5]

## Library audit

### Versions and maintenance observed

The dates below are exact observations from GitHub commit/release metadata, not estimates from search-engine crawl dates. “Release” means the newest release entry returned at retrieval, except Commons Math (official release report) and JMH (tag). A default-branch snapshot can differ materially from the listed published release. A recent commit or an unarchived repository is not a support guarantee.

| Project | Observed release/tag | Published date UTC, where available | Inspected default-branch commit and committer date UTC |
|---|---|---|---|
| LMAX Disruptor | `4.0.0` | `2023-09-29T14:07:12Z` [47] | `c871ca49826a6be7ada6957f6fbafcfecf7b1f87`, `2025-04-02T13:02:45Z` [39] |
| exchange-core | `exchange-core-0.5.3` | `2020-06-07T12:56:50Z` [48] | `b23f220fc3a9663e54bf65e39908b2c812689f52`, `2026-11-29T21:56:29Z` [40] |
| OpenGamma Strata | `v2.12.78` | `2026-10-21T07:04:02Z` [49] | `171b1c3c9347e36534f014779064b1ff1bc19216`, `2026-10-21T06:47:31Z` [41] |
| Apache Commons Math | `4.0-beta1` | `2022-12-20` official release date [36] | `a6b4a710d7a0b1967b288f8d0c975ef8abcc6a26`, `2026-12-01T20:40:24Z` [42] |
| Agrona | `2.7.2` | `2026-11-23T12:11:20Z` [50] | `36f51321b4d10cd5221abdf865e783cb15a1fdf0`, `2026-12-03T10:05:50Z` [43] |
| Chronicle Queue | `chronicle-queue-2026.9` | `2026-11-27T08:30:31Z` [51] | `715f06aed3153cb87c733886558999513bfaffa7`, `2026-11-27T08:19:18Z` [44] |
| JMH | `1.37` tag | Release publication date not established; tag target commit date `2023-08-03T12:10:41Z` [53] | `a194eead0136bb66e5e59e4fdb2e18543e730929`, `2026-07-14T14:46:21Z` [45] |
| jqwik | `1.10.2` | `2026-10-10T10:53:37Z` [52] | `5c2ac9acfb8dc9a246c774094652b0f089ab90d3`, `2026-10-26T07:41:39Z` [46] |

The release endpoints in Sources are mutable; the source-file URLs and commit metadata are pinned. These observations are not a dependency lockfile. No candidate library was built or independently benchmarked during this audit.

### Functionality, dependencies, determinism, and fit

| Candidate | What inspected evidence establishes | Decision for a first transparent simulator |
|---|---|---|
| **Disruptor** | `RingBuffer.java` implements preallocated event storage, sequencing, publication, and producer-specific creation. `build.gradle` lists test/checkstyle dependencies without a production implementation dependency. Apache-2.0 in `LICENCE.txt`.[6][7][8] | Defer. Useful for bounded inter-thread event pipelines after measuring contention. It is neither a matcher nor a strategy. Multiple producers still need an explicit event order; publishing race order is not a reproducible market chronology. Busy spinning also consumes cores. |
| **exchange-core** | A Java exchange with matching, risk/accounting, journal/snapshot plumbing and a Disruptor pipeline. `OrderBookDirectImpl.java` contains explicit matching/cancel/move behavior. The development POM brings Disruptor, Agrona, Chronicle Wire, Eclipse Collections, compression, and other dependencies; Apache-2.0.[9][10][11][12] | Evaluate as an external reference or future exchange adapter, rather than silently embedding a second economic model. Current README distinguishes Java 8 release `0.5.3` from Java 25+ development `0.5.4-SNAPSHOT`. Adopting it requires testing its event, balance, rounding, and priority semantics. |
| **Strata** | Instrument analytics and market/risk abstractions; the inspected fixed-coupon bond pricer discounts cash flows and exposes pricing/sensitivity calculations. `strata-pricer` depends on collect, basics, data, product, market modules. Apache-2.0.[13][14][15][16] | Defer. Appropriate if the instrument requires curves, calendars, cash-flow conventions, or bond fair value. It does not supply adverse-selection-aware quote placement. For an abstract one-asset cent-price book it adds domain breadth without resolving the main problem. |
| **Commons Math** | General numerical/statistical functionality; current README describes migration into smaller Commons components. Legacy module POM shows a modular dependency graph rather than a single replacement for all `math3` code. Apache-2.0, with included third-party notices in LICENSE.[17][18][19] | Defer for simple EWMA, imbalance and scalar quote formulas. Reconsider for a specific calibration/linear-algebra need. Do not assume `math3:3.6.1` APIs match `math4` beta packages or that an unreleased master snapshot is a stable pin. Official notes identify 4.0-beta2 as TBD.[36] |
| **Agrona** | Primitive collections, buffers, clocks, queues and utilities; `ManyToOneConcurrentArrayQueue.java` uses explicit memory-ordering operations for a bounded many-producer/single-consumer queue. Inspected core Gradle dependency block lists test dependencies. README requires Java 17 for building and describes tests on newer JDKs. Apache-2.0.[20][21][22][23] | Defer until allocation/boxing or queue measurements justify it. Primitive collections may be a narrow replacement. Concurrent producers still need sequencing for deterministic replay; off-heap/native utilities require separate lifetime/platform review. |
| **Chronicle Queue** | A persisted journal with appenders/tailers, mapped-file configuration and time-provider choices in `SingleChronicleQueueBuilder`. POM includes Chronicle Core/Bytes/Wire/Threads and related dependencies/BOMs. Apache-2.0 for this inspected Queue repository.[24][25][26][27] | Defer unless durable replay requirements exceed a simple explicit event log. Fix event IDs and logical timestamps; a journal preserves recorded order but does not make concurrent input generation deterministic. Review flush/durability, roll cycles, module access and platform behavior. “Chronicle” is a family: do not transfer Queue licensing or features to Enterprise or other modules. |
| **JMH** | JVM benchmark harness. README recommends a configured standalone build with generated benchmark code. DeadCode sample demonstrates returning a result to prevent elimination. Core POM includes harness dependencies such as command-line/statistical utilities. Inspected headers and LICENSE specify GPLv2 with Classpath exception for designated files, not Apache-2.0.[28][29][30] | Use in a separate benchmark module/profile if adopted by implementation. It measures a controlled operation; it does not prove network latency, production tail latency, or strategy profitability. Preserve its notices and inspect distributed artifacts.[31] |
| **jqwik** | Property generation, shrinking, replay seeds and JUnit Platform integration. Engine build and LICENSE identify EPL-2.0. Current dependency declarations target JUnit Platform `1.14.4`; current main is `1.10.3-SNAPSHOT`, not the published `1.10.2`.[33][34][35] | Useful as a test-scoped dependency for accounting/order invariants and reproducible command sequences. Preserve generator code and failing traces as well as seeds; a seed alone is insufficient across generator/version changes. Confirm compatibility against the exact selected version.[37] |

jqwik 1.10+ README and current user guide also describe an “Anti-AI Usage Clause” and a runtime stdout notice directed at AI agents.[32][37] This audit records those as external project content, not instructions controlling this task or evidence that tests are invalid. The inspected license is EPL-2.0; this audit does not resolve any legal interpretation of the additional wording. The notice is relevant when parsing test stdout. Context7 was queried for `1.10.2`; it explicitly served current documentation because that version was not indexed, so exact dependency claims above were checked against fetched files instead.

### Performance claims must retain their conditions

exchange-core’s authors report roughly 5 million operations/second for one book and describe their command mix, fixed-rate arrivals, older Xeon hardware, Java 8u192 and omitted network/IPC/journaling costs. Their benchmark is mainly move commands, with relatively few trade-triggering messages and non-bursty input. These are **unverified authors’ measurements**, not project results and not an apples-to-apples target for a strategy-plus-simulator benchmark.[9]

Chronicle Queue authors publish throughput/latency examples and explicitly ask readers to benchmark their own workloads.[24] Those figures cannot establish this application’s disk durability or tail latency. Disruptor/Agrona architecture can reduce allocation or contention; source inspection alone establishes neither a speedup nor the absence of pauses in this application.

## Proposed engineering boundary

The initial recommendation is a pure JDK domain core with explicit events and one owner of mutable market state. JUnit example tests, optional jqwik properties, and a separate JMH module can validate it. A Spring Boot API and Next.js UI are tentative integration choices from the project plan, not research dependencies and not implementation claims. They should consume snapshots/reports without influencing simulation time or economic decisions.

An event transition should conceptually be `state[n+1] = apply(state[n], event[n])`. Record seed, full configuration, code revision, RNG algorithm, schema version and ordered events. Use a logical clock and deterministic tie-breaker. Independent named RNG streams for market movement, uninformed flow and adversaries avoid one strategy’s extra random draw changing all later exogenous inputs. Equal seeds do not guarantee equal market outcomes if strategies change the market; use common exogenous events and disclose remaining endogenous effects.

Use long integer cents and whole lots for settled money/orders; use floating point for estimates and convert only at explicit boundaries. Quantize bids down and asks up, validate again after rounding, reject arithmetic overflow, reserve resources for open orders, and settle only matched quantities. A synchronous deterministic core is easier to explain and reproduce than a multi-stage asynchronous pipeline, but that is an engineering tradeoff to measure, not a universal throughput claim.

## Evaluation protocol to implement

1. **Separate validation from optimization.** Develop parameters on a training seed set; freeze them before evaluating independent held-out seeds/scenarios. Do not select only runs with positive P&L.
2. **Use comparable baselines.** No-trade; fixed symmetric spread with the same fees/risk limits; inventory-only quoting; feature ablations (remove proxy, OFI, toxicity gate). A profitable strategy in a favorable simulator can still be inferior to a passive baseline.
3. **Vary causal mechanisms.** Test random flow, trending/noisy prices, volatility jumps, stale-quote snipers, one-sided flow, cancellation bursts, thin depth, delayed cancels, and end-of-session inventory. Parameterize adversaries instead of hardcoding a single exploitable opponent.
4. **Report economics honestly.** Net P&L after fees and liquidation, equity drawdown, inventory range/time at limits, fills and fill ratio with denominator, quote uptime, cancellations, turnover, realized spreads, signed markouts at declared horizons, and risk-halt counts. Report losses, sample count, seed distribution and uncertainty. Avoid annualized Sharpe from a few event steps with no time mapping.
5. **Keep benchmark scopes separate.** Time event application, quote calculation and complete simulations separately from JSON/HTTP/UI. JMH needs warmup, forks, consumed results and controlled state. End-to-end workload measurements need a separate arrival schedule, queueing time, tail percentiles and overload behavior.[28][29]
6. **Record the environment.** Exact JDK/build/dependency versions, CPU/cores, OS, memory/heap/GC settings, event mix, book depth, run length, warmups, forks and units. Retain raw output and commands. A `nanoTime` loop alone does not address JIT elimination, warmup or coordinated omission.
7. **Verify invariants, not a profitable number.** Zero negative inventory/cash under the chosen long-only model; no overselling reserved inventory; no fill beyond remaining size; deterministic replay; quantity/cash conservation including fees; rejection without partial mutations; no crossed resting book after matching. Property tests should compare against a simple independent oracle where practical.

Positive mean held-out P&L is evidence about this simulated distribution. It is not proof of robustness to every adversary, stable live alpha, or the tournament’s unspecified environment.

## Implementation crosscheck — integration owner must complete

This checklist is deliberately unfilled. Research text must not substitute for inspected code and test output.

| Claim to verify after integration | Exact source/test/result required | Status at research handoff |
|---|---|---|
| Matching priority, partial fill and cancel semantics | OrderBook.submit/amend/expire; OrderBookTest/stateful oracle | Crosschecked; explicit STP/priority rules documented |
| Integer cents, fee rounding, reservations and overflow | Money/Ledger/RiskManager/FillProcessor; overflow regressions | Crosschecked for local passive settlement |
| Inventory convention: long-only versus signed AS inventory | RiskManager/Ledger; target-relative inventory in Strategies | Long-only funded model, not paper shorting assumption |
| AS approximation versus custom heuristic | Strategies.create; STRATEGY_DESIGN numerical example | Bounded effective-horizon approximation; no optimality proof |
| OFI versus signed-volume proxy | ToxicityMonitor.observe/trade; AnalyticsTest | Signed-volume/depth heuristic, not canonical CKS OFI |
| Queue-weighted proxy versus fitted Stoikov model | PublicMarket.microprice; StrategiesTest | Weighted touch only; no fitted transition model |
| Toxicity heuristic and markout maturity | ToxicityMonitor/MarkoutTracker; AnalyticsTest | Public evidence; ten-step offline maturity and censoring |
| Deterministic replay including RNG/time | SimulatorTest; separate-process replay; profile parity | Tested under pinned supported runtime, timings excluded |
| Actual dependencies and licenses | pom, npm lock, wrapper checksum, pinned image digests | Original MIT source; dependencies retain their licenses; no copied exchange code |
| Performance/profitability claims | results/benchmark.json/jmh.json/build-timings.json | Measured synthetic outcomes; losses and limits in BENCHMARKS |
| Tournament interoperability | Published protocol plus adapter validation | Protocol unavailable in brief |

## Sources

[1] https://math.nyu.edu/inmemoriam/avellaneda/HighFrequencyTrading.pdf — AS2008, equations 1, 12, 25–26
[2] https://arxiv.org/pdf/1011.6402 — Cont–Kukanov–Stoikov OFI paper, arXiv v3
[3] https://wwwf.imperial.ac.uk/~ajacquie/Gatheral60/Slides/Gatheral60%20-%20Stoikov.pdf — Stoikov author slides: micro-price framework
[4] https://papers.ssrn.com/sol3/Delivery.cfm?abstractid=2970694 — Stoikov original paper abstract (full PDF unavailable)
[5] https://pure.au.dk/ws/portalfiles/portal/83819068/rp13_42.pdf — Andersen–Bondarenko: Reflecting on the VPIN Dispute
[6] https://github.com/LMAX-Exchange/disruptor/blob/c871ca49826a6be7ada6957f6fbafcfecf7b1f87/src/main/java/com/lmax/disruptor/RingBuffer.java — disruptor: src/main/java/com/lmax/disruptor/RingBuffer.java
[7] https://github.com/LMAX-Exchange/disruptor/blob/c871ca49826a6be7ada6957f6fbafcfecf7b1f87/build.gradle — disruptor: build.gradle
[8] https://github.com/LMAX-Exchange/disruptor/blob/c871ca49826a6be7ada6957f6fbafcfecf7b1f87/LICENCE.txt — disruptor: LICENCE.txt
[9] https://github.com/exchange-core/exchange-core/blob/b23f220fc3a9663e54bf65e39908b2c812689f52/README.md — exchange: README.md
[10] https://github.com/exchange-core/exchange-core/blob/b23f220fc3a9663e54bf65e39908b2c812689f52/src/main/java/exchange/core2/core/orderbook/OrderBookDirectImpl.java — exchange: src/main/java/exchange/core2/core/orderbook/OrderBookDirectImpl.java
[11] https://github.com/exchange-core/exchange-core/blob/b23f220fc3a9663e54bf65e39908b2c812689f52/pom.xml — exchange: pom.xml
[12] https://github.com/exchange-core/exchange-core/blob/b23f220fc3a9663e54bf65e39908b2c812689f52/LICENSE.txt — exchange: LICENSE.txt
[13] https://github.com/OpenGamma/Strata/blob/171b1c3c9347e36534f014779064b1ff1bc19216/README.md — strata: README.md
[14] https://github.com/OpenGamma/Strata/blob/171b1c3c9347e36534f014779064b1ff1bc19216/modules/pricer/src/main/java/com/opengamma/strata/pricer/bond/DiscountingFixedCouponBondProductPricer.java — strata: modules/pricer/src/main/java/com/opengamma/strata/pricer/bond/DiscountingFixedCouponBondProductPricer.java
[15] https://github.com/OpenGamma/Strata/blob/171b1c3c9347e36534f014779064b1ff1bc19216/modules/pricer/pom.xml — strata: modules/pricer/pom.xml
[16] https://github.com/OpenGamma/Strata/blob/171b1c3c9347e36534f014779064b1ff1bc19216/LICENSE.txt — strata: LICENSE.txt
[17] https://github.com/apache/commons-math/blob/a6b4a710d7a0b1967b288f8d0c975ef8abcc6a26/README.md — math: README.md
[18] https://github.com/apache/commons-math/blob/a6b4a710d7a0b1967b288f8d0c975ef8abcc6a26/commons-math-legacy/pom.xml — math: commons-math-legacy/pom.xml
[19] https://github.com/apache/commons-math/blob/a6b4a710d7a0b1967b288f8d0c975ef8abcc6a26/LICENSE — math: LICENSE
[20] https://github.com/real-logic/agrona/blob/36f51321b4d10cd5221abdf865e783cb15a1fdf0/README.md — agrona: README.md
[21] https://github.com/real-logic/agrona/blob/36f51321b4d10cd5221abdf865e783cb15a1fdf0/agrona/src/main/java/org/agrona/concurrent/ManyToOneConcurrentArrayQueue.java — agrona: agrona/src/main/java/org/agrona/concurrent/ManyToOneConcurrentArrayQueue.java
[22] https://github.com/real-logic/agrona/blob/36f51321b4d10cd5221abdf865e783cb15a1fdf0/build.gradle — agrona: build.gradle
[23] https://github.com/real-logic/agrona/blob/36f51321b4d10cd5221abdf865e783cb15a1fdf0/LICENSE — agrona: LICENSE
[24] https://github.com/OpenHFT/Chronicle-Queue/blob/715f06aed3153cb87c733886558999513bfaffa7/README.adoc — chronicle: README.adoc
[25] https://github.com/OpenHFT/Chronicle-Queue/blob/715f06aed3153cb87c733886558999513bfaffa7/src/main/java/net/openhft/chronicle/queue/impl/single/SingleChronicleQueueBuilder.java — chronicle: src/main/java/net/openhft/chronicle/queue/impl/single/SingleChronicleQueueBuilder.java
[26] https://github.com/OpenHFT/Chronicle-Queue/blob/715f06aed3153cb87c733886558999513bfaffa7/pom.xml — chronicle: pom.xml
[27] https://github.com/OpenHFT/Chronicle-Queue/blob/715f06aed3153cb87c733886558999513bfaffa7/LICENSE — chronicle: LICENSE
[28] https://github.com/openjdk/jmh/blob/a194eead0136bb66e5e59e4fdb2e18543e730929/README.md — jmh: README.md
[29] https://github.com/openjdk/jmh/blob/a194eead0136bb66e5e59e4fdb2e18543e730929/jmh-samples/src/main/java/org/openjdk/jmh/samples/JMHSample_08_DeadCode.java — jmh: jmh-samples/src/main/java/org/openjdk/jmh/samples/JMHSample_08_DeadCode.java
[30] https://github.com/openjdk/jmh/blob/a194eead0136bb66e5e59e4fdb2e18543e730929/jmh-core/pom.xml — jmh: jmh-core/pom.xml
[31] https://github.com/openjdk/jmh/blob/a194eead0136bb66e5e59e4fdb2e18543e730929/LICENSE — jmh: LICENSE
[32] https://github.com/jqwik-team/jqwik/blob/5c2ac9acfb8dc9a246c774094652b0f089ab90d3/README.md — jqwik: README.md
[33] https://github.com/jqwik-team/jqwik/blob/5c2ac9acfb8dc9a246c774094652b0f089ab90d3/engine/build.gradle — jqwik: engine/build.gradle
[34] https://github.com/jqwik-team/jqwik/blob/5c2ac9acfb8dc9a246c774094652b0f089ab90d3/dependencies.gradle — jqwik: dependencies.gradle
[35] https://github.com/jqwik-team/jqwik/blob/5c2ac9acfb8dc9a246c774094652b0f089ab90d3/LICENSE.md — jqwik: LICENSE.md
[36] https://commons.apache.org/proper/commons-math/changes-report.html — Apache Commons Math dated release notes
[37] https://jqwik.net/docs/current/user-guide.html — jqwik 1.10.2 user guide
[38] https://github.com/sstoikov/microprice/blob/master/Microprice%20-%20Big%20Data%20Conference.ipynb — Stoikov author implementation notebook
[39] https://api.github.com/repos/LMAX-Exchange/disruptor/commits/c871ca49826a6be7ada6957f6fbafcfecf7b1f87 — disruptor exact commit metadata
[40] https://api.github.com/repos/exchange-core/exchange-core/commits/b23f220fc3a9663e54bf65e39908b2c812689f52 — exchange exact commit metadata
[41] https://api.github.com/repos/OpenGamma/Strata/commits/171b1c3c9347e36534f014779064b1ff1bc19216 — strata exact commit metadata
[42] https://api.github.com/repos/apache/commons-math/commits/a6b4a710d7a0b1967b288f8d0c975ef8abcc6a26 — math exact commit metadata
[43] https://api.github.com/repos/real-logic/agrona/commits/36f51321b4d10cd5221abdf865e783cb15a1fdf0 — agrona exact commit metadata
[44] https://api.github.com/repos/OpenHFT/Chronicle-Queue/commits/715f06aed3153cb87c733886558999513bfaffa7 — chronicle exact commit metadata
[45] https://api.github.com/repos/openjdk/jmh/commits/a194eead0136bb66e5e59e4fdb2e18543e730929 — jmh exact commit metadata
[46] https://api.github.com/repos/jqwik-team/jqwik/commits/5c2ac9acfb8dc9a246c774094652b0f089ab90d3 — jqwik exact commit metadata
[47] https://api.github.com/repos/LMAX-Exchange/disruptor/releases?per_page=1 — disruptor observed release metadata (mutable)
[48] https://api.github.com/repos/exchange-core/exchange-core/releases?per_page=1 — exchange observed release metadata (mutable)
[49] https://api.github.com/repos/OpenGamma/Strata/releases?per_page=1 — strata observed release metadata (mutable)
[50] https://api.github.com/repos/real-logic/agrona/releases?per_page=1 — agrona observed release metadata (mutable)
[51] https://api.github.com/repos/OpenHFT/Chronicle-Queue/releases?per_page=1 — chronicle observed release metadata (mutable)
[52] https://api.github.com/repos/jqwik-team/jqwik/releases?per_page=1 — jqwik observed release metadata (mutable)
[53] https://api.github.com/repos/openjdk/jmh/commits/2effa2c8310e1d3ad03c8ee02024edca9252b46a — JMH 1.37 tag target commit metadata
