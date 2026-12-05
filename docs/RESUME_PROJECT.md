# Resume and portfolio

> Phase II continuation: see [continuation guide](PHASE2_CONTINUATION.md), [task tracker](PHASE2_TASK_TRACKER.md) and [verification](PHASE2_VERIFICATION.md) for newer implementation and evidence. Earlier measurements below retain their original scope.

Recommended title: **Orchid — Adversarial Market-Making Engine** (deterministic Java trading laboratory).

One line: Built a Java21 synthetic exchange and inventory-aware market maker with exact accounting, independent risk controls and a connected quantitative research terminal.

## Two bullets
- Engineered a deterministic Java21 FIFO matching simulator with partial fills, cancellation/expiry, self-trade prevention, funded order reservations and idempotent integer-money accounting; verified with unit, property and API/system tests.
- Compared five quoting strategies across nine synthetic regimes and five evaluation seeds, adding public-flow defenses, matured markouts and a seven-view Next/React terminal; preserved raw results and documented losses, baselines and model limitations.

## Three bullets
- Implemented a single-writer Java21 exchange/ledger/risk pipeline with exact reconciliation, finite price-time queues and seeded replay across JVM processes.
- Evaluated fixed, inventory, volatility, Avellaneda–Stoikov-inspired and adaptive quoting against configurable opposing agents, fee/latency stresses and controlled defensive ablations.
- Delivered REST/SSE integration, interactive charts/replay, pinned local/container builds, JMH/JFR measurement and an evidence-based AI audit with corrected regression cases.

## Portfolio description
AMME explores how quoting logic can earn spread while losing to information and inventory risk. The project couples a finite FIFO exchange to a funded long-only ledger and an independent pre-trade gate. Its adaptive strategy uses public weighted-touch, EWMA volatility, flow/depth toxicity and cost/latency buffers. A separate terminal supports experiments and audit without owning financial state. Evaluation preserves paired-seed results, a funded buy-and-hold reference, unfavorable scenarios and component ablations. Independent review found and corrected overflow, estimator-clock, serialization, formatting and streaming bugs. The official Yubi tournament adapter remains blocked on the external protocol; no live trading or ranking is claimed.

LinkedIn description: “Developed a reproducible Java market microstructure laboratory with exact accounting, adversarial simulation, explainable quoting/risk and a live research dashboard. Focused on invariant testing, honest quantitative evaluation and technical defense. Synthetic results and limitations are published with source and reproducible commands.”

Skills demonstrated: Java21, collections/algorithms, checked numeric arithmetic, deterministic simulation, risk/accounting models, REST/SSE, React/TypeScript, property tests, JMH/JFR, containerization and technical documentation. Relevant roles: Java backend engineer, trading-systems graduate engineer, software engineer in test, financial-platform engineer and performance-oriented systems developer.

Interview talking points: why opposite open orders cannot be netted for safety; how partial-fill fee rounding changes capital; why future markouts cannot guide past decisions; why LP refresh and competitor latency limit realism; how gzip can break a correct SSE endpoint; and why aggregate P&L does not establish alpha. Use the final measured tables from BENCHMARKS only if you can reproduce them. Do not claim production usage, real-market profitability, tournament rank, formal proof or your personal review of files you have not studied.

## Phase II wording

- Built a deterministic Java market simulator with FIFO matching, independent order-risk checks, exact P&L attribution and fixed-horizon adverse-selection labels.
- Implemented and evaluated two experimental quoting policies across seeded synthetic regimes and retained the control after both failed a predeclared execution-quality gate.

These statements describe simulated evaluation. They do not imply live trading, tournament placement or personal review beyond the work actually performed.

## Current evidence correction

Describe Phase III only as a relative synthetic-market result: ADAPTIVE_V2 passed predeclared relative gates versus control, but absolute exogenous mean P&L remained negative (−4,870.72 cents/run). Do not claim profit, real trading, tournament success, or a performance rank. The complete run/protocol provenance is under `results/phase3/`.
