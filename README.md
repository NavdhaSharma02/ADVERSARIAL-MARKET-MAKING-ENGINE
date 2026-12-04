# AMME — Adversarial Market-Making Engine

A deterministic **Java 21 market microstructure laboratory** with a finite FIFO exchange, five quoting strategies, adversarial order flow, independent funded risk controls and a connected research terminal.

Built for **Problem 3 — Yubi × VIT Engineering Campus Challenge**. This is simulated trading only. It requires no credentials, paid APIs, external market data or real-money account. Tournament integration awaits Yubi's official protocol.

![Actual running research terminal](docs/screenshots/overview.png)

*Actual container-backed dashboard, not a mockup. Browser QA uses seed 4242, informed opposing flow and explicit strategy/cost parameters; it differs from the CLI sample below.*

## Run the evaluation

```bash
make run
```

Prerequisites: **Java 21**, make, curl or wget, unzip, and internet for initial Maven dependencies. Set `JAVA_HOME` on a new machine; the helper also discovers the installed Temurin path on this Linux host. The checked-in Maven Wrapper pins Maven 3.9.11 and verifies its distribution SHA-256. No system Maven is needed.

The command builds, runs the Java tests, evaluates 2,000 synthetic steps with ADAPTIVE/MIXED seed 42, checks every-step invariants and identical replay, prints real results, saves `results/sample.json`, then exits. Frozen-source cold dependency/distribution-cache build **36.08 s**, warm **7.33 s** (initial experiments:77.83 s/16.77 s), both below three minutes. Java installation and Docker/frontend downloads are separate prerequisites; OS/network caches were uncontrolled. See [timing evidence](results/build-timings.json).

An actual financial extract from the generated sample (prices and money are integer cents):

```json
{
  "config": {
    "seed": 42,
    "steps": 2000,
    "strategy": "ADAPTIVE",
    "regime": "MIXED",
    "latencySteps": 2,
    "feeBps": 1,
    "volatility": 2.0,
    "liquidity": 30,
    "defenseEnabled": true
  },
  "summary": {
    "pnl": -2583,
    "finalEquity": 1497417,
    "fees": 1147,
    "fills": 256,
    "fillRate": 0.3113755078351712,
    "invariantsVerified": true
  },
  "deterministicReplay": true
}
```

The sample loses money. That is preserved deliberately; a positive spread does not guarantee profit.

## Launch the full stack

```bash
docker compose up --build
```

Open **http://localhost:3000**. REST API: http://localhost:8080/api/health. Compose binds both ports to loopback, builds pinned images, runs Java tests during the image build and starts the connected terminal. Docker Engine/Compose and sufficient disk/RAM are required. Actual container build/start, HTTP, SSE and browser verification passed. Stop with `docker compose down`.

For development, use Java 21 and **Node 26.13.1 / npm 12.2.3**:

```bash
make server        # terminal 1
make dashboard     # terminal 2: locked install + Next development server
```

The core evaluation needs neither server nor frontend. Financial packages import only JDK classes; Spring/JSON concerns live at the application boundary.

## What is implemented

- Price-time priority, finite depth, limit/market orders, partial fills, cancel/replace, expiry, unique IDs, self-trade prevention and configurable book tick/lot increments.
- Seeded public/private market boundary, independent exogenous random streams, virtual clock, discrete cancellation/replacement latency and nine regimes.
- FIXED, INVENTORY, VOLATILITY, AVELLANEDA and ADAPTIVE strategies; configurable gamma/k/size/spread, reproducible calibration and independent feature ablations.
- Seven required opposing roles plus spoof/cancel and burst patterns; all executions pass through the same FIFO book.
- Public flow/depth toxicity evidence, offline informed-label diagnostics and matured/censored ten-step trade markouts.
- Long-only cash/inventory reservations, conservative split-fill fees, position/order/notional/rate/stale limits, drawdown breaker, emergency cancellation and exact average-cost reconciliation.
- Immutable REST/SSE publication with bounded clients and sampled histories; seven working terminal views, real comparison/export and deterministic replay.

## Architecture

```mermaid
flowchart LR
  M[Seeded market / adapter] --> B[FIFO exchange]
  B --> P[Public observations]
  P --> Q[Fair value / volatility / toxicity / quoting]
  Q --> T[Latency intentions]
  T --> R[Independent risk reservations]
  R --> B
  B --> F[Idempotent executions]
  F --> L[Integer ledger]
  L --> R
  L --> V[Invariants / metrics / replay]
  V --> C[Headless CLI]
  V --> A[Optional Spring REST / bounded SSE]
  A --> U[Next / React terminal]
```

One writer owns each financial run. The UI consumes copies and cannot authorize orders. The core is package-modular rather than JPMS; no distributed infrastructure or specialized queue is justified by this workload. [Architecture](docs/ARCHITECTURE.md), [ADRs](docs/adr), [source map](docs/CODEBASE_MAP.md).

## Measured outcomes

225 evaluation rows: nine synthetic regimes × five independent seeds × five strategies. Another 54 rows cover opponents, ablations, fees and latency; six rows test 2k/20k run lengths. Each strategy below has 45 outcomes; amounts are major currency units and include all modeled fees.

| Strategy | Mean net P&L | Sample SD | Mean excess over funded buy-and-hold |
|---|---:|---:|---:|
| Fixed | +8.58 | 85.97 | −92.39 |
| Inventory | +7.13 | 81.41 | −93.85 |
| Volatility | +11.81 | 101.33 | −89.15 |
| Avellaneda approximation | +10.72 | 89.85 | −90.24 |
| Adaptive | +45.78 | 128.11 | −55.19 |

**All strategies trail funded buy-and-hold on average.** Adaptive's higher synthetic mean does not establish real-market alpha, universal resilience or tournament performance. Losses, variability, paired seed-block analysis, model assumptions and system metrics are in [BENCHMARKS](docs/BENCHMARKS.md) and [raw JSON](results/benchmark.json).

![Measured regime comparison](results/regime-heatmap.png)

JMH uses two forks, three warm-ups and five measured iterations per fork; full-step latency, allocation/GC/JFR and the filled 100,000-step stress are reported separately. Do not confuse virtual latency, JMH operation cost and measured full-engine step latency.

## Verify and reproduce

```bash
make test          # Java unit/property/API tests + submission format/word count
make benchmark     # paired financial scenarios and systems JSON
make jmh           # separate forked component measurements
make profile       # JFR recording and profiled full-engine report
make charts        # pinned Python plotting environment; PNGs from actual JSON
make demo          # docker compose up --build
make clean         # remove generated Java build output
```

Current evidence: **43 Java test methods, zero failures/errors/skips; 690 generated property checks; three frontend formatting regressions; four-JVM replay; container HTTP/SSE/browser workflows**. Automated axe reports zero violations across seven views. No previous visual baseline or manual screen-reader audit exists; neither full accessibility certification nor formal verification is claimed. [Verification JSON](results/verification.json), [testing guide](docs/TESTING.md), [browser evidence](results/browser-qa.json).

After starting the stack:

```bash
python3 tests/integration/http_smoke.py
python3 tests/integration/stream_proxy.py
cd dashboard && npm test
# Optional browser reproduction after installing Playwright Chromium:
node tests/browser-qa.mjs
```

The browser script uses an installed compatible Chromium or `PLAYWRIGHT_CHROMIUM_EXECUTABLE_PATH`. It exercises controls, opponent/parameter submission, all views, comparison, replay, export, responsive layouts and disconnected states; screenshots are in [docs/screenshots](docs/screenshots).

## Engineering lessons and limits

Independent review corrected sell/depth overflow, repeated volatility decay, unstable cross-JVM mixture serialization and undefined ratios. Integration corrected fee/drawdown formatting, gzip-buffered idle SSE and Docker context overwriting dependencies. Actual counterexamples and tests are recorded in the [AI audit](docs/AI_ASSISTANCE_LOG.md).

The model is single-asset and long-only, with stylized LP replenishment and asymmetric competitor latency. Counterparty funding, historical replay, durable recovery and the official asynchronous tournament adapter are not implemented. Historical identity maps grow with activity even when observations are bounded. Measurements come from a shared host; no hard latency, security certification, live-trading readiness or production use is claimed. [Known limitations](docs/KNOWN_LIMITATIONS.md), [final audit](docs/FINAL_AUDIT.md).

## Repository and learning route

`src/main/java/com/marketmaker` contains domain, book, matching, simulation, strategies, adversaries, accounting, risk, execution, analytics, adapter and optional API/application packages. `src/test` mirrors them; root `tests` holds executable system/adversarial/replay checks. `dashboard` is the terminal, `benchmarks` JMH/plot configuration, `configs` sample/seed splits, `results` actual evidence, `scripts` reproducibility utilities, and `docs` the technical and teaching guides.

Start with [Complete Project Guide](docs/COMPLETE_PROJECT_GUIDE.md), then [Market Making from Scratch](docs/MARKET_MAKING_FROM_SCRATCH.md), [Implementation Walkthrough](docs/IMPLEMENTATION_WALKTHROUGH.md), [Invariants](docs/INVARIANTS.md) and [Financial Mathematics](docs/FINANCIAL_MATHEMATICS.md). Prepare with [Interview Q&A](docs/INTERVIEW_PREPARATION.md), [Technical Defense](docs/TECHNICAL_DEFENSE.md) and [Resume wording](docs/RESUME_PROJECT.md).

Submission: [assessment traceability](docs/ASSESSMENT_REQUIREMENTS.md), [SUBMISSION.md](SUBMISSION.md), [deployment/freeze instructions](docs/DEPLOYMENT.md), [tournament checklist](docs/TOURNAMENT_INTEGRATION.md). Confirm the undated Sunday cutoff and reviewer repository access with the coordinator; send the actual frozen SHA separately. No remote push has been performed. Original source is MIT; dependencies retain their own licenses.

## Phase II continuation

The research platform now includes exact reference-eligible economic markouts, independent bid and ask intentions, queue-preserving persistent liquidity, and the experimental `ADAPTIVE_V2` and `ADAPTIVE_SIDE_AWARE` strategies. The historical strategies remain available. See [the continuation guide](docs/PHASE2_CONTINUATION.md) and [task tracker](docs/PHASE2_TASK_TRACKER.md) for the current verification and experiment status. The dashboard reads completed local experiment summaries from `results/phase2/continuation/publication.json`; regenerate that compact file with `python3 scripts/publish_phase2.py` after new stages finish.
