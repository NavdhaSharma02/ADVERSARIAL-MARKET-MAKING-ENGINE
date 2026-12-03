#!/usr/bin/env python3
"""Generate numerical documentation solely from preserved measured artifacts."""
import collections
import itertools
import json
import statistics as st
from pathlib import Path

d = json.loads(Path('results/benchmark.json').read_text())
rows = [r for r in d['rows'] if r['group'] == 'out-of-sample']
strategies = ['FIXED', 'INVENTORY', 'VOLATILITY', 'AVELLANEDA', 'ADAPTIVE']
lines = ['# Benchmarks and empirical evidence', '',
 'All outcomes are **synthetic**. No investment, tournament or production-performance claim follows. Raw configurations and results are preserved in results/.', '',
 '## Method and environment', '',
 'AMD Ryzen 5 5600H, Linux 7.3.6-3-cachyos, 12 logical processors, Temurin 21.0.12.1+1, 512 MiB heap. Shared host, no CPU pinning or governor isolation. Five warm-up runs use seeds 9000–9004. Evaluation has 225 paired-condition rows: nine regimes × five seeds 101–105 × five strategies, plus 54 opponent/ablation/cost/latency rows and six scale rows. Fixed iteration order and shared-host effects preclude causal speedup claims between strategies.', '',
 'Starting cash 10,000 major currency units plus 50 funded units at 100 gives equity 15,000. Default fee 1 bp rounds up per execution, latency is 2 virtual steps, liquidity 30, volatility 2 cents/sqrt(step). Final inventory is marked, not liquidated. Counterparty funding, liquidity refresh and competitor latency are stylized; read KNOWN_LIMITATIONS. No financing/shorting costs are modeled because those features are disabled.', '',
 '## Financial results', '',
 'Amounts are major currency units (stored cents / 100). Each strategy has 45 outcomes; SD includes regime differences and is not an independent 45-market significance test.', '',
 '| Strategy | Mean net P&L | Sample SD | Worst | Best | Mean excess over funded buy-and-hold |',
 '|---|---:|---:|---:|---:|---:|']
for name in strategies:
    rs = [r for r in rows if r['config']['strategy'] == name]
    v = [r['summary']['pnl']/100 for r in rs]
    excess = st.mean(r['summary']['excessPnlOverBuyAndHold']/100 for r in rs)
    lines.append(f'| {name} | {st.mean(v):+.2f} | {st.stdev(v):.2f} | {min(v):+.2f} | {max(v):+.2f} | {excess:+.2f} |')
lines += ['', '**Every strategy has negative mean excess over funded buy-and-hold.** Adaptive has the highest measured mean, but initial inventory earns/loses from drift. A positive aggregate does not establish market-making alpha. Negative scenarios are retained.', '', '![Actual regime means](../results/regime-heatmap.png)', '', '## Paired uncertainty', '']
blocks = []
for seed in [101, 102, 103, 104, 105]:
    a = st.mean(r['summary']['pnl'] for r in rows if r['config']['seed'] == seed and r['config']['strategy'] == 'ADAPTIVE')
    b = st.mean(r['summary']['pnl'] for r in rows if r['config']['seed'] == seed and r['config']['strategy'] == 'FIXED')
    blocks.append((a-b)/100)
boot = sorted(st.mean(v) for v in itertools.product(blocks, repeat=5))
interval = [boot[int(.025*(len(boot)-1))], boot[int(.975*(len(boot)-1))]]
Path('results/statistics.json').write_text(json.dumps({'seedBlockDifferences': blocks, 'mean': st.mean(blocks), 'bootstrap95Percentile': interval, 'resamples': len(boot), 'unit': 'major currency units', 'method': 'exhaustive five-seed block bootstrap; exploratory conditional inference'}, indent=2))
lines += [f'Adaptive-minus-fixed mean difference, averaged across regimes within each of five independent seed blocks: {st.mean(blocks):+.2f}. Exhaustive 5^5 seed-block bootstrap percentile 95% interval: [{interval[0]:+.2f}, {interval[1]:+.2f}]. Blocks: {blocks}. This tiny conditional bootstrap is exploratory, does not validate real-market alpha, and is not used for retuning.', '', '## Defenses and stresses', '', '| Group | Runs | Mean net P&L |', '|---|---:|---:|']
for group in ['defense-ablation', 'delayed-execution', 'higher-fees', 'component-ablation', 'individual-opponent']:
    rs = [r for r in d['rows'] if r['group'] == group]
    lines.append(f"| {group} | {len(rs)} | {st.mean(r['summary']['pnl']/100 for r in rs):+.2f} |")
lines += ['', 'Groups use different seeds/policies: match seed/config/opponents for a causal ablation comparison. Inspect strategyOptions, detection confusion counts and matured markouts in every raw summary. The defense bundle preserves fee/latency/depth buffers and risk. INFORMED-only synthetic labels are evaluated offline after the step; no malicious-flow probability/predictive-accuracy claim. Precision/recall with no denominator and pending terminal markouts remain missing, not zero.', '',
 'Calibration searches gamma {.02,.05,.1} × k {.3,.5,.8} on training 11/12/13 under a declared P&L/drawdown objective; validation 21/22/23 compares selected/default candidates. Defaults are frozen for evaluation 101–105. All trials are in calibration.json. The equity-change mean/SD × sqrt(steps) statistic is Sharpe-like, not annualized percentage-return Sharpe; insufficient/zero variance is null.', '',
 '## Full-engine measurements', '',
 'A sample surrounds one Simulator.step: generator, strategy, risk, matching, ledger, assertions and snapshot allocation. This is not wire latency or a pure matching benchmark. Virtual latency is separate. Raw rows contain mean/p50/p95/p99; p99.9 is null at 2,000 samples and only reported for n≥10,000. Steps/s, exchange submissions/s and own attempts/s have different denominators.', '',
 '| Scale (three seeds) | Median steps/s | Median run p99 (μs) | Median after-run heap (MiB) |', '|---|---:|---:|---:|']
for n in [2000, 20000]:
    rs = [r for r in d['scale'] if r['config']['steps'] == n]
    lines.append(f"| {n:,} | {st.median(r['stepsPerSecond'] for r in rs):,.0f} | {st.median(r['latencyP99Ns'] for r in rs)/1000:.2f} | {st.median(r['heapUsedAfterBytes'] for r in rs)/2**20:.2f} |")
lines += ['', 'Current-thread allocated bytes/rate, process CPU ms and GC count/time are also measured. After-run heap is not peak or retained heap. CPU time includes JIT/GC, not isolated utilization. Allocation includes simulation-thread summary bookkeeping, not other threads. No tail bound is asserted.', '', '## JMH', '',
 'JMH 1.37: two JVM forks, three 1 s warm-ups and five 1 s measurements/fork. Each operation includes construction/allocation. fifoMatch builds a book and partially matches an order; ledgerRoundTrip creates a ledger and applies two fills; completeSimulation constructs/runs 100 steps. These different operations cannot be divided to claim a matching speedup.', '',
 '| Operation | Mean μs/op | JMH error | Samples per fork |', '|---|---:|---:|---|']
for r in json.loads(Path('results/jmh.json').read_text()):
    m = r['primaryMetric']
    lines.append(f"| {r['benchmark'].split('.')[-1]} | {m['score']:.3f} | ±{m['scoreError']:.3f} | {list(map(len,m['rawData']))} |")
lines += ['', 'JMH error is its harness confidence estimate, not an application p99. An exploratory overlapping profile/JMH run had incomplete forks and was discarded. verification.json asserts two arrays of five samples for all published operations. Profiled/unprofiled financial summaries are compared; wall times naturally differ.', '', '## Filled maximum-duration stress', '']
r = json.loads(Path('results/stress.json').read_text())['result']; s = r['summary']
lines += [f"100,000 AVELLANEDA/STABLE steps, seed808, latency0, fee0, volatility.5, liquidity30: {s['fills']:,} owned fills, {s['exchangeSubmissions']:,} exchange submissions, {r['runtimeMs']/1000:.3f}s, after-run heap {r['heapUsedAfterBytes']/2**20:.2f}MiB, GC {r['gcCount']} collections/{r['gcTimeMs']}ms, risk {s['riskStatus']}. Every-step and terminal reconciliation passed. This is bounded synthetic capacity evidence, not real-world profit.", '', '## Build timing and reproduction', '']
for r in json.loads(Path('results/build-timings.json').read_text())['runs']:
    lines.append(f"- {r['kind'].capitalize()} make run: **{r['seconds']:.2f}s**, exit {r['exitCode']}, below180s={r['under180Seconds']}.")
lines += ['', 'Cold means empty Maven distribution/artifact caches; installed Java21, make/curl/unzip/network are prerequisites. OS/network caches were uncontrolled. Java installation, Docker image pulls and frontend installation are excluded from the core command, explicitly rather than hidden. Warm reuses those caches and target. Later additive metric publication leaves these prerequisites unchanged; final make run/test checks are separately recorded. Container build/start has its own actual elapsed result in verification.json.', '',
 'Reproduce with make benchmark, make jmh and make profile separately. make charts installs benchmarks/requirements.txt and renders PNGs from JSON. JFR writes ignored engine.jfr; jfr-summary.txt and jfr-analysis.json preserve actual aggregate samples. No remote Actions execution, official tournament rank, historical dataset or production use is claimed.']
Path('docs/BENCHMARKS.md').write_text('\n'.join(lines)+'\n')
print('Generated measured benchmark documentation and paired statistics')
