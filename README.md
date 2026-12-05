# Adversarial Market-Making Engine

Adversarial Market-Making Engine is a local research terminal for testing market-making strategies against a deterministic synthetic exchange, with risk checks and financial attribution kept in the Java engine. AMME remains the repository acronym in package names and historical experiment artifacts.

**Candidate:** Navdha Sharma · 23BCT0133 · VIT Vellore<br>
**Assessment:** Yubi Engineering Campus Challenge · Problem 3 — Adversarial Market-Making Agent<br>
**Repository:** [NavdhaSharma02/ADVERSARIAL-MARKET-MAKING-ENGINE](https://github.com/NavdhaSharma02/ADVERSARIAL-MARKET-MAKING-ENGINE)

![Adversarial Market-Making Engine trading overview from the local simulation dashboard](deliverables/screenshots/01-trading-overview.png)

*The dashboard shows simulated exchange data. It is not a live trading application.*

## Overview

The project studies the trade-off between spread capture, adverse selection, inventory exposure and transaction costs. A deterministic Java 21 event loop drives a price-time FIFO order book, opponent agents, independent risk admission, an integer-cent ledger and two separate valuation references. A Next.js dashboard reads published engine state over REST and server-sent events; it does not own or mutate financial state.

## Getting started

For deployed website:

Live Demo Password: navdha_yubi_amme

Otherwise:

Run the sample from the repository root:

```bash
make run
```

Requires Java 21 and `make`. Maven dependencies download on the first run; no API keys, external market feed or paid service is needed. The sample uses seed 42 and the frozen `PHASE3_PROMOTED_ADAPTIVE_V2` configuration. The accepted result is **−2,856 cents net P&L on 505 filled units**, with deterministic replay and invariants verified. Generated output goes to ignored `runs/`.

Run the web application with Docker Compose:

```bash
docker compose up --build
```

Open <http://localhost:3000>. The REST health endpoint is <http://localhost:8080/api/health>. Stop with `docker compose down`. If Maven Central DNS is unavailable in the container builder, the documented host-network build workaround is in [deployment notes](docs/DEPLOYMENT.md); the ordinary Compose command still requires working dependency access.

For local dashboard development use `make server` in one terminal and `make dashboard` in another. More commands are listed under [testing and reproducibility](#testing-and-reproducibility).

## System architecture

```mermaid
flowchart LR
  M[Seeded market and adapter] --> B[Price-time FIFO exchange]
  B --> O[Consistent public observation]
  O --> S[Fair value, volatility, toxicity, strategy]
  S --> Q[Delayed quote intention]
  Q --> R[Independent risk gate]
  R --> B
  B --> F[Idempotent executions]
  F --> L[Integer-cent ledger and attribution]
  L --> E[Metrics, history and replay]
  E --> A[REST and SSE]
  A --> U[Adversarial Market-Making Engine dashboard]
```

Each simulation run has one state-owning event loop. Bid/ask price levels use ordered maps and FIFO queues; order IDs are indexed separately. Prices and cash use checked integer cents, and doubled cents represent half-cent references. Risk reserves capital and inventory for live orders before they can reach the book.

## Trading strategies

FIXED, INVENTORY, VOLATILITY and AVELLANEDA provide baselines. ADAPTIVE_CONTROL preserves the historical formula; ADAPTIVE_FIXED corrects the composition of inventory and toxicity quantity reductions. ADAPTIVE_V2 is the current frozen application preset, and ADAPTIVE_SIDE_AWARE remains available for comparison. Strategy inputs contain public observations only; latent prices, opponent identity, future marks and regime labels stay outside the runtime boundary.

The selected Phase III configuration was promoted **relative to its synthetic control** after a predeclared validation and one held-out evaluation. This does not mean the strategy is absolutely profitable. Its held-out mean exogenous P&L was −4,870.72 cents per run (95% seed-block interval −5,934.96 to −3,813.74), versus −14,017.92 cents for control. The paired improvement was +9,147.19 cents (95% interval +9,034.00 to +9,263.06). More than 70% of the paired advantage came from the TRENDING regime, which limits broader claims. The historical Phase II decision remains `RETAIN_CONTROL`; Phase III results do not rewrite it.

## Financial correctness and risk

The engine checks order lifecycle, FIFO priority, bounded fills, unique executions, duplicate-report idempotency, reservation accounting, capital and position limits, deterministic replay and exact reconciliation through automated tests. These checks are empirical software verification, not formal proof. Exogenous valuation is a synthetic research reference, not established real-market fair value.

## Experimental results

The frozen held-out experiment used 100 seed blocks and 14,000 run records. It measured public and exogenous execution contribution separately, total and normal-scenario quantity, inventory, drawdown and regime results. Both absolute exogenous P&L means were negative. No real-market return, tournament ranking, Sharpe annualization or profitability claim is made. Raw and compressed evidence, manifests and decisions are indexed in [Phase III evidence](docs/PHASE3_EVIDENCE_INDEX.md).

## Testing and reproducibility

```bash
make test       # Java/JUnit/jqwik, API and submission checks
make benchmark  # deterministic local scenario matrix
make jmh        # component microbenchmarks
make profile    # Java Flight Recorder sample
make charts     # charts saved under ignored runs/charts/
make demo       # Docker Compose application
```

The current local verification reports 86 Java test methods, no failures/errors/skips, five jqwik properties and 890 generated checks. The dashboard suite reports six tests; TypeScript and the Next.js production build pass. The latest sample command took 3.125 seconds with Maven dependencies already cached and generated Java output present. Clean-checkout and Docker timings, environment and limitations are recorded in [release closure verification](docs/RELEASE_CLOSURE_VERIFICATION.md). The sample value is a reproducibility check, not a performance or return claim.

## Documentation

- [Complete project guide](docs/COMPLETE_PROJECT_GUIDE.md)
- [Architecture](docs/ARCHITECTURE.md) · [financial mathematics](docs/FINANCIAL_MATHEMATICS.md) · [strategy design](docs/STRATEGY_DESIGN.md)
- [Invariants](docs/INVARIANTS.md) · [testing](docs/TESTING.md) · [benchmarks](docs/BENCHMARKS.md)
- [Technical defense](docs/TECHNICAL_DEFENSE.md) · [assessment traceability](docs/ASSESSMENT_REQUIREMENTS.md)
- [Final delivery and verification](docs/FINAL_DELIVERY_REPORT.md) · [known limitations](docs/KNOWN_LIMITATIONS.md)

## Limitations

Markets, opposing agents and the exogenous reference are synthetic. The official Yubi tournament protocol and adapter details were not provided, so tournament compatibility is unverified. Repository reviewer permissions and the calendar date for the Sunday 5:00 PM IST cutoff require external confirmation. The consumed one-shot final seed range was not rerun. Absolute profitability and broad generalization were not established.

## Candidate

**Navdha Sharma**<br>
VIT Vellore · 23BCT0133<br>
Yubi Engineering Campus Challenge · Problem 3 — Adversarial Market-Making Agent
