# Benchmarks and empirical evidence

> Phase II continuation: see [continuation guide](PHASE2_CONTINUATION.md), [task tracker](PHASE2_TASK_TRACKER.md) and [verification](PHASE2_VERIFICATION.md) for newer implementation and evidence. Earlier measurements below retain their original scope.

All outcomes are **synthetic**. No investment, tournament or production-performance claim follows. Raw configurations and results are preserved in results/.

## Method and environment

AMD Ryzen 5 5600H, Linux 7.3.6-3-cachyos, 12 logical processors, Temurin 21.0.12.1+1, 512 MiB heap. Shared host, no CPU pinning or governor isolation. Five warm-up runs use seeds 9000–9004. Evaluation has 225 paired-condition rows: nine regimes × five seeds 101–105 × five strategies, plus 54 opponent/ablation/cost/latency rows and six scale rows. Fixed iteration order and shared-host effects preclude causal speedup claims between strategies.

Starting cash 10,000 major currency units plus 50 funded units at 100 gives equity 15,000. Default fee 1 bp rounds up per execution, latency is 2 virtual steps, liquidity 30, volatility 2 cents/sqrt(step). Final inventory is marked, not liquidated. Counterparty funding, liquidity refresh and competitor latency are stylized; read KNOWN_LIMITATIONS. No financing/shorting costs are modeled because those features are disabled.

## Financial results

Amounts are major currency units (stored cents / 100). Each strategy has 45 outcomes; SD includes regime differences and is not an independent 45-market significance test.

| Strategy | Mean net P&L | Sample SD | Worst | Best | Mean excess over funded buy-and-hold |
|---|---:|---:|---:|---:|---:|
| FIXED | +8.58 | 85.97 | -267.08 | +300.73 | -92.39 |
| INVENTORY | +7.13 | 81.41 | -278.52 | +127.91 | -93.85 |
| VOLATILITY | +11.81 | 101.33 | -307.57 | +200.00 | -89.15 |
| AVELLANEDA | +10.72 | 89.85 | -301.58 | +138.16 | -90.24 |
| ADAPTIVE | +45.78 | 128.11 | -265.25 | +368.39 | -55.19 |

**Every strategy has negative mean excess over funded buy-and-hold.** Adaptive has the highest measured mean, but initial inventory earns/loses from drift. A positive aggregate does not establish market-making alpha. Negative scenarios are retained.

![Actual regime means](../results/regime-heatmap.png)

## Paired uncertainty

Adaptive-minus-fixed mean difference, averaged across regimes within each of five independent seed blocks: +37.20. Exhaustive 5^5 seed-block bootstrap percentile 95% interval: [+28.55, +45.13]. Blocks: [44.83111111111111, 45.37333333333334, 23.46888888888889, 45.028888888888886, 27.314444444444444]. This tiny conditional bootstrap is exploratory, does not validate real-market alpha, and is not used for retuning.

## Defenses and stresses

| Group | Runs | Mean net P&L |
|---|---:|---:|
| defense-ablation | 5 | -5.95 |
| delayed-execution | 5 | -5.64 |
| higher-fees | 5 | -48.62 |
| component-ablation | 12 | -30.61 |
| individual-opponent | 27 | -35.09 |

Groups use different seeds/policies: match seed/config/opponents for a causal ablation comparison. Inspect strategyOptions, detection confusion counts and matured markouts in every raw summary. The defense bundle preserves fee/latency/depth buffers and risk. INFORMED-only synthetic labels are evaluated offline after the step; no malicious-flow probability/predictive-accuracy claim. Precision/recall with no denominator and pending terminal markouts remain missing, not zero.

Calibration searches gamma {.02,.05,.1} × k {.3,.5,.8} on training 11/12/13 under a declared P&L/drawdown objective; validation 21/22/23 compares selected/default candidates. Defaults are frozen for evaluation 101–105. All trials are in calibration.json. The equity-change mean/SD × sqrt(steps) statistic is Sharpe-like, not annualized percentage-return Sharpe; insufficient/zero variance is null.

## Full-engine measurements

A sample surrounds one Simulator.step: generator, strategy, risk, matching, ledger, assertions and snapshot allocation. This is not wire latency or a pure matching benchmark. Virtual latency is separate. Raw rows contain mean/p50/p95/p99; p99.9 is null at 2,000 samples and only reported for n≥10,000. Steps/s, exchange submissions/s and own attempts/s have different denominators.

| Scale (three seeds) | Median steps/s | Median run p99 (μs) | Median after-run heap (MiB) |
|---|---:|---:|---:|
| 2,000 | 64,712 | 26.51 | 114.45 |
| 20,000 | 56,517 | 32.82 | 194.66 |

Current-thread allocated bytes/rate, process CPU ms and GC count/time are also measured. After-run heap is not peak or retained heap. CPU time includes JIT/GC, not isolated utilization. Allocation includes simulation-thread summary bookkeeping, not other threads. No tail bound is asserted.

## JMH

JMH 1.37: two JVM forks, three 1 s warm-ups and five 1 s measurements/fork. Each operation includes construction/allocation. fifoMatch builds a book and partially matches an order; ledgerRoundTrip creates a ledger and applies two fills; completeSimulation constructs/runs 100 steps. These different operations cannot be divided to claim a matching speedup.

| Operation | Mean μs/op | JMH error | Samples per fork |
|---|---:|---:|---|
| completeSimulation | 1115.503 | ±32.384 | [5, 5] |
| fifoMatch | 0.402 | ±0.008 | [5, 5] |
| ledgerRoundTrip | 0.071 | ±0.002 | [5, 5] |

JMH error is its harness confidence estimate, not an application p99. An exploratory overlapping profile/JMH run had incomplete forks and was discarded. verification.json asserts two arrays of five samples for all published operations. Profiled/unprofiled financial summaries are compared; wall times naturally differ.

## Filled maximum-duration stress

100,000 AVELLANEDA/STABLE steps, seed808, latency0, fee0, volatility.5, liquidity30: 29,664 owned fills, 1,140,012 exchange submissions, 1.855s, after-run heap 298.60MiB, GC 22 collections/220ms, risk OK. Every-step and terminal reconciliation passed. This is bounded synthetic capacity evidence, not real-world profit.

## Build timing and reproduction

- Cold make run: **36.08s**, exit 0, below180s=True.
- Warm make run: **7.33s**, exit 0, below180s=True.

Cold means empty Maven distribution/artifact caches; installed Java21, make/curl/unzip/network are prerequisites. OS/network caches were uncontrolled. Java installation, Docker image pulls and frontend installation are excluded from the core command, explicitly rather than hidden. Warm reuses those caches and target. Later additive metric publication leaves these prerequisites unchanged; final make run/test checks are separately recorded. Container build/start has its own actual elapsed result in verification.json.

Reproduce with make benchmark, make jmh and make profile separately. make charts installs benchmarks/requirements.txt and renders PNGs from JSON. JFR writes ignored engine.jfr; jfr-summary.txt and jfr-analysis.json preserve actual aggregate samples. No remote Actions execution, official tournament rank, historical dataset or production use is claimed.

## Phase II foundation

The above benchmark is historical Phase I evidence. Phase II repeats its scenarios with corrected observations and exact attribution. TRENDING supplied 85.2% of the historical ADAPTIVE-minus-FIXED mean advantage. The original calibration candidate was not used as the default in the primary benchmark. See PHASE2_EXPERIMENT_RESULTS.

## Phase II continuation

Validation results and the predeclared retain-control decision are in `PHASE2_EXPERIMENT_RESULTS.md`. They are synthetic and use validation seeds, not the reserved final split. The ablation artifact contains 1,440 runs on training seeds with default candidate configurations. It isolates individual feature settings within the simulator and does not establish causal performance in a real market.

The fixed-duration systems matrix used 2,000 steps, five seeds per cell and one worker. Median actual opposing arrivals increased from 2,000 to 10,000 and 20,000 at 1×, 5× and 10×. Median full-step throughput for refresh liquidity was 33,722, 30,460 and 29,439 steps/s. Persistent liquidity measured 31,042, 30,185 and 23,904 steps/s. These are observed end-to-end simulation step rates, not exchange order latency or JMH microbenchmarks. Raw per-run timings, p95/p99 samples, allocation observations and submission counts are in `results/phase2/continuation/systems`. Other local services were present and the machine was not dedicated, so figures are environment-specific.

A versioned JMH run used three one-second warmups, five one-second measurements and two forks for each operation. Mean times were 1,525.10 µs per 100-step complete simulation, 0.455 µs per FIFO match and 0.0797 µs per ledger round trip. These are microbenchmark measurements under the recorded JMH setup, not end-to-end network latency. Full raw iterations and JVM metadata are in `results/phase2/continuation/jmh.json` and `jmh.log`.

## Completion measurements

Six fresh JVM processes measured CPU time and peak resident set with Linux `wait4`, including JVM startup and runtime threads. At 1× and 10× arrivals peak RSS was 133,012 and 227,664 KiB for refresh liquidity, and 165,864 and 228,272 KiB for persistent liquidity. These are one seeded run per cell on a shared host, rather than peak Java heap or retained-heap measurements. Raw process metrics are in `results/phase2/completion/process-measurements`. The updated source ran `make run` in 9.57 seconds from a fresh target with a populated Maven cache and 7.68 seconds warm.

The final production-only `make run` completed in 78.03 seconds with empty Maven distribution and artifact caches and in 22.84 seconds warm. Java 21 and basic build tools were preinstalled. A preceding full-test version took 181.00 seconds under shared-host load; its log is retained. Full tests remain available separately through `make test`.

The final snapshot-overhead probe alternated full-history and metrics-only runs after one warm-up in each mode. Across five 2,000-step seeds, median wall time was 619.33 ms with history and 480.97 ms with metrics only. Median current-thread allocation was 81,823,232 and 59,486,264 bytes respectively. The probe checked inventory, P&L, fees, fills, both attribution snapshots and exogenous-path fingerprint for equality on each seed. Full mode retained 1,001 history samples and metrics mode retained two. These are small shared-host measurements with fixed ordering, not a statistically controlled speedup claim. Raw rows are in `results/phase2/completion/snapshot-overhead.jsonl`.

A later run on the source with quote-decision explanations used the same JMH schedule but a heavily loaded shared host. It reported 29,801.76 µs for the 100-step simulation, 8.672 µs for FIFO matching and 0.846 µs for the ledger round trip. The FIFO 99.9% error was 14.914 µs, exceeding its mean. Treat these results as noisy environment-specific observations, not evidence of a regression or a controlled comparison with the earlier run. Full forks and errors are in `results/phase2/completion/jmh-final.json`.

A repeated snapshot probe additionally compared the final quote intention, quote reasons and complete recorded quote-outcome lists for each of the five seeds. All comparisons passed. Its separate timing and allocation observations are in `results/phase2/completion/snapshot-overhead-r2.jsonl`.

The final 20,000-step full-engine timing runs report p99.9 because each has at least 10,000 samples. The five observed p99.9 values were 24.368, 1.594, 2.024, 0.823 and 1.923 ms, with median 1.923 ms. These are measured simulation-step durations on a shared host, not network or simulated exchange latency. The first observation is retained, and the spread illustrates environmental variability. Raw records are in `results/phase2/completion/duration-20k-final`.

## Phase III held-out experiment (separate from historical Phase II)

The one-shot frozen final matrix selected ADAPTIVE_V2 relative to synthetic control. Its absolute exogenous P&L mean is −4,870.72 cents/run (95% CI −5,934.96 to −3,813.74), while the paired mean improvement is +9,147.19 cents/run (95% CI +9,034.00 to +9,263.06). Public net execution contribution/unit is +2.5158 cents and exogenous net execution contribution/unit is −1.8453 cents. The final run comprised 14,000 rows, covered 100 complete seed blocks and was executed once. Over 70% of positive paired advantage is TRENDING; broad generalization is restricted. Raw records, paired data, protocol, checksums and gates are under `results/phase3/final/`. Do not merge these numbers into Phase I or II result tables.
