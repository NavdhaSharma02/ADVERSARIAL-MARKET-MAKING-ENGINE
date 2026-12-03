# Problem 3 — Adversarial Market-Making Agent
Candidate Name: Aayush Dwivedi  
Institution & Roll Identifier: VIT Vellore | 24BCT0058  
GitHub Repository Link: https://github.com/NavdhaSharma02/ADVERSARIAL-MARKET-MAKING-ENGINE  
Target Commit Hash: 15bf9fc590eeaf44b69b153f0ebffb3ae4c2ed67

Hash convention: this is the reviewed integration base, **not** the final frozen submission. Supply the actual final `git rev-parse HEAD` separately to the coordinator; embedding a commit’s own final SHA would change it. Confirm the coordinator’s required convention and calendar deadline.

### 1. Problem Definition
A market maker supplies liquidity through bid/ask quotes while controlling inventory and losses from better-informed counterparties. Spread alone is not profit. This submission evaluates mathematical quoting under explicit synthetic assumptions; it does not claim live-market profitability or verified tournament compatibility.

### 2. Solution Approach with usecase
Run `make run` for tested, deterministic sample evaluation and JSON results. In the terminal, configure seed, regime, opponent, costs and strategy parameters, then inspect actual executions, risk, markouts and replay. Five strategies share funded risk constraints and exogenous random streams. Simplicity and reproducibility take priority over specialized infrastructure.

### 3. User Interface Design wherever applicable
The Next.js/React terminal has seven views: overview, live market, laboratory, adversarial intelligence, risk, analytics and audit/replay. REST controls and bounded SSE supply actual engine observations. Currency, percentages, missing observations and synthetic-trading labels are explicit. Screenshots and browser/accessibility evidence are preserved.

### 4. System Architecture & Technical Approach
Java21 core packages are independent of Spring/UI. Ordered price maps, FIFO queues and ID lookup implement finite price-time matching, partial fills, cancellation, expiry, amendments and self-trade prevention. Integer cents and checked arithmetic settle money; average-cost allocation preserves residual basis. Baselines cover fixed, inventory, volatility and bounded Avellaneda–Stoikov-inspired quoting. Adaptive quoting combines public weighted touch, EWMA volatility, signed-flow/depth evidence and cost/latency buffers. Training, validation and evaluation seeds are separate. The effective horizon and simulator assumptions are documented.

### 5. Invariants, Concurrency & Edge Conditions
One writer serializes each simulation. An independent gate reserves worst-case cash, split-fill fees and sell inventory, limits outstanding exposure and latches drawdown protection. Execution identities prevent duplicate settlement. Per-step reconciliation, unit/property/API tests, random operation sequences and separate-process replay cover priority, overflow, stale data and lifecycle boundaries. Immutable publications isolate financial mutation from bounded streaming I/O. These are tested guarantees under stated assumptions, not formal verification.

### 6. Empirical Benchmarks & Performance Metrics
Nine synthetic regimes × five evaluation seeds × five strategies produce225 paired scenario rows, plus54 stress/ablation/opponent rows and six2k/20k scale runs. Mean net P&L in currency units: FIXED8.58, INVENTORY7.13, VOLATILITY11.81, AVELLANEDA10.72, ADAPTIVE45.78; adaptive sample SD128.11. All average excess returns versus funded buy-and-hold are negative. Starting equity15,000 includes50 units at100; base fee1bp, latency2 steps, volatility2 cents/step and liquidity30. Ryzen5600H/Linux/Temurin21,512MiB measurements, cold/warm builds36.08s/7.33s, complete JMH forks and raw percentiles are recorded in results and BENCHMARKS.md. No annualization or tournament ranking is claimed.

### 7. Trade-Off Analysis & Scalability Limits
A single writer favors auditability over intra-run parallelism. Depth scans, sorting, snapshot allocation and retained order/execution IDs limit scale; bounded chart history does not bound all memory. Tenfold run length is measured, not tenfold arrival-rate capacity. Production would need durable recovery, session-scoped deduplication, calibrated liquidity and an official asynchronous exchange adapter. Synthetic LP refresh and competitor latency are material limitations.

### 8. AI Assistance Audit Log (Mandatory)
Codex/T3, gpt-6.1-sol, assisted research, implementation, testing, review and documentation. Independent AI review reproduced extreme sell/depth overflow, repeated volatility decay and nondeterministic mixture summaries; regression tests now cover corrections. Browser testing exposed gzip-buffered SSE: only a10-byte header arrived while idle. Disabling Next compression and adding a two-second proxy regression restored startup. UI fees/drawdown formatting were also corrected. AI_ASSISTANCE_LOG records evidence and verification; AI-executed review is not claimed as the candidate’s personal review.
