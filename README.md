# AMME — Adversarial Market-Making Engine

A Java 21 market microstructure laboratory with a deterministic FIFO exchange, inventory-aware market-making strategies, adversarial flow, funded risk controls, exact financial attribution, reproducible experiments and a connected quantitative dashboard.

Built for **Problem 3 — Yubi × VIT Engineering Campus Challenge**. This is simulated trading only: no credentials, paid APIs, external market data or real-money account are required. Official Yubi tournament protocol details were not available, so compatibility is not claimed.

![Actual running quantitative dashboard](docs/screenshots/phase3-overview.png)

![Phase III evidence panel from the running dashboard](docs/screenshots/phase3-analytics.png)

*Screenshot from the local Compose-backed application and browser QA; all displayed data is simulated.*

## Run locally

```bash
make run
```

Requires Java 21 and `make`; initial Maven dependency downloads require network access. Maven Wrapper pins Maven 3.9.11 and verifies its distribution checksum. The command runs a deterministic 2,000-step synthetic ADAPTIVE_V2 scenario, verifies invariants and deterministic replay, prints real run metrics and writes only to ignored `runs/sample.json`.

In a clean checkout, `make run` took **26.17 seconds** with an isolated empty Maven artifact cache (Maven Wrapper distribution preinstalled), then **3.52 seconds** warm. Both are below the 180-second limit. The 78.03-second R3 empty-cache measurement is from an older source revision. Exact commands and artifact preservation checks are recorded in `docs/PHASE3_VERIFICATION.md` and `results/phase3/verification.json`.

## Current Phase III decision

The original Phase II decision remains **RETAIN_CONTROL** under its original public-execution floor. A separate, prospective Phase III protocol was frozen before new validation. ADAPTIVE_V2 passed those relative gates and was evaluated once on held-out seed blocks.

| Final metric | ADAPTIVE_CONTROL | ADAPTIVE_V2 |
|---|---:|---:|
| Mean exogenous net P&L/run | −140.18 | −48.71 |
| Paired exogenous improvement | — | +91.47 (95% CI +90.34 to +92.63) |
| Public net execution contribution / filled unit | 2.1244¢ | 2.5158¢ |
| Exogenous net execution contribution / filled unit | −1.8195¢ | −1.8453¢ |
| Total filled quantity | 411,445 | 201,775 |
| Mean absolute active inventory | 13.90 | 5.62 |
| 95th-percentile drawdown | 0.1013 | 0.0688 |

Both absolute exogenous P&L means are negative. The outcome is **relative promotion against a synthetic control**, not demonstrated absolute profitability. More than 70% of the positive paired advantage came from TRENDING, so broad generalization is restricted. The exogenous reference is a synthetic research signal, not real-market fair value. Full seed-level evidence and gate decisions are in [the evidence index](docs/PHASE3_EVIDENCE_INDEX.md).

## Full stack

```bash
docker compose up --build
```

Open `http://localhost:3000`; REST health is at `http://localhost:8080/api/health`. Docker Engine and Compose are required. The backend serves actual simulation state, REST configuration/results and bounded SSE updates. The dashboard supports overview, live market, strategy lab, adversarial intelligence, risk, analytics and audit replay. The Phase III analytics panel clearly shows public and exogenous contribution separately, frozen gate results and negative absolute profitability. Development commands: `make server` and `make dashboard`.

## Architecture

```mermaid
flowchart LR
  M[Seeded market / adapter] --> B[FIFO exchange]
  B --> O[Public observation]
  O --> S[Fair value / volatility / toxicity / strategy]
  S --> Q[Delayed quote intention]
  Q --> R[Independent risk gate]
  R --> B
  B --> F[Idempotent fills]
  F --> L[Integer-cent ledger and attribution]
  L --> E[Metrics / replay]
  E --> API[REST / SSE]
  API --> UI[Next.js terminal]
```

The headless core has a single writer per run. The UI receives published copies and cannot authorize orders. Prices, fees and balances use checked integer units; doubled cents represent half-cent references. Matching uses ordered price levels and FIFO queues; cash/inventory reservations include outstanding orders and conservative split-fill fees.

## Strategies and experiment controls

FIXED, INVENTORY, VOLATILITY, AVELLANEDA, ADAPTIVE_CONTROL, ADAPTIVE_FIXED, ADAPTIVE_V2 and ADAPTIVE_SIDE_AWARE are selectable. Control preserves the historical sizing behavior. ADAPTIVE_FIXED composes inventory quantity reduction before toxicity scaling. Validation/final protocols use balanced positive and negative trend direction, both market models, nine regimes and identical risk constraints. Opponent behavior labels and future marks remain outside the strategy API.

The final Phase III run used 14,000 records across the frozen final matrix, preserved in `results/phase3/final/runs.jsonl`. The validation run used 4,000 records in `results/phase3/validation/runs.jsonl`. Their protocol JSON, frozen plans, checksums, aggregates, per-seed pairs, replay records and decisions are versioned under `experiments/` and `results/phase3/`. Do not rerun the one-shot final script; its reserved seeds have already been consumed.

## Verify

```bash
make test          # Java, jqwik, REST tests and submission checker
make benchmark     # small reproducible synthetic sample matrix
make jmh           # separate component microbenchmarks
make profile       # Java Flight Recorder run
make charts        # charts generated from result artifacts
make demo          # Compose stack
make clean
```

Latest recorded verification: 79 Java test methods, 0 failures/errors/skips; five jqwik properties and 890 generated checks; three frontend tests; TypeScript and production frontend build; healthy Compose engine; REST/SSE and all seven browser workflows. Browser QA reported no console errors or axe violations. Visual regression is inconclusive without a prior baseline; manual screen-reader review was not performed. See [verification evidence](docs/PHASE3_VERIFICATION.md).

## Repository map

- `src/main/java/com/marketmaker/` — domain, FIFO book/matching, simulation, strategy, risk, accounting, API and CLI.
- `src/test/java/` — Java unit, property and API tests; `tests/` — integration and scenario checks.
- `dashboard/` — Next.js/TypeScript terminal and browser tests.
- `experiments/`, `results/phase2/`, `results/phase3/` — frozen protocols and versioned evidence. Phase II evidence is retained unchanged.
- `docs/` — assessment traceability, research, mathematical foundations, architecture, testing, audits and interview/learning material.

## Study and known limits

Start with [market making from scratch](docs/MARKET_MAKING_FROM_SCRATCH.md), then [financial mathematics](docs/FINANCIAL_MATHEMATICS.md), [complete project guide](docs/COMPLETE_PROJECT_GUIDE.md), [source map](docs/CODEBASE_MAP.md), [strategy design](docs/STRATEGY_DESIGN.md), [invariants](docs/INVARIANTS.md), [benchmarks](docs/BENCHMARKS.md) and [technical defense](docs/TECHNICAL_DEFENSE.md). The [final audit](docs/FINAL_AUDIT.md) and [known limitations](docs/KNOWN_LIMITATIONS.md) describe synthetic-model assumptions, retained event identities, external tournament blockers and the lack of demonstrated absolute profitability. No official submission or remote publication is claimed.
