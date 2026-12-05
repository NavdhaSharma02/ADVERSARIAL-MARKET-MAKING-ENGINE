# Problem 3 — Adversarial Market-Making Agent

Candidate Name: Aayush Dwivedi  
Institution: VIT Vellore  
Roll Identifier: 24BCT0058  
GitHub Repository Link: https://github.com/NavdhaSharma02/ADVERSARIAL-MARKET-MAKING-ENGINE  
Target Commit Hash: Provide the frozen local release SHA separately; the current Phase III result used source checkpoint `9539696f8dd461fad97a09260ab99dcfa3e715d9`.

A Git commit cannot contain its own final SHA. This is a local review candidate; repository publication and official submission are not claimed.

### 1. Problem Definition

A market maker supplies bid and ask liquidity while managing inventory and the risk that informed order flow trades against stale quotes. Spread capture must be evaluated after fees, adverse selection and inventory changes. This project studies those trade-offs in a deterministic synthetic market; it does not claim real-market profitability.

### 2. Solution Approach with Use Case

Run `make run` for a seeded market and invariant checks, or use the laboratory to compare quoting strategies under identical market conditions. The exchange applies price-time FIFO. Independent risk admission reserves cash and inventory before an order reaches the book. Experiments separate public-reference and exogenous-reference valuation. The Yubi tournament interface remains an adapter boundary because official protocol details were unavailable.

### 3. User Interface Design

A responsive Next.js terminal exposes overview, live market, strategy laboratory, adversarial intelligence, risk, analytics and replay. It displays actual engine state and Phase III evidence, explicitly distinguishes simulation from live markets, and reports missing data rather than substituting fabricated results.

### 4. System Architecture and Technical Approach

The Java 21 core uses integer-cent accounting, deterministic event sequencing and a single-writer simulation. FIXED, INVENTORY, VOLATILITY, AVELLANEDA and ADAPTIVE_CONTROL remain comparators. ADAPTIVE_FIXED corrects legacy size composition; ADAPTIVE_V2 and ADAPTIVE_SIDE_AWARE add separately tested defensive features. Public inputs exclude latent price, opponent identity, future markouts and regime labels. Economic markouts use valid exact-horizon references; invalid or terminal observations are censored.

Application defaults use frozen `PHASE3_PROMOTED_ADAPTIVE_V2`: weighted touch 1.0, inventory 0.24, volatility 1.5, defense 12, minimum half-spread 4 cents, base quantity 3, queue preservation and age limit 10. Explicit parameters take precedence; exogenous references stay offline.

### 5. Invariants, Concurrency and Edge Conditions

The independent risk gate accounts for outstanding reservations; execution IDs prevent duplicate ledger application. The final correction suite covers 86 Java/JUnit tests, five jqwik properties with 890 generated checks, and 16 deterministic promoted-strategy audit configurations. Matching, lifecycle, attribution and replay are checked; these are automated tests, not formal proof.

### 6. Empirical Benchmarks and Performance Metrics

Under the frozen Phase III protocol, ADAPTIVE_V2 was promoted relative to ADAPTIVE_CONTROL after one held-out run on 100 seed blocks. Mean exogenous P&L was −4,870.72 cents/run (95% CI −5,934.96 to −3,813.74); control was −14,017.92. Paired improvement was +9,147.19 cents (95% CI +9,034.00 to +9,263.06). Both absolute means are negative, so profitability is not established. Public execution contribution was 2.5158 versus 2.1244 cents/unit; exogenous contribution was −1.8453 versus −1.8195. TRENDING accounts for more than 70% of positive paired advantage, restricting generalization.

Environment: Java 21.0.12.1+1, Linux amd64, Ryzen 5 5600H/12 logical CPUs, 512 MiB heap. `make run` measured 26.17 s with an empty Maven artifact cache (wrapper preinstalled), 3.52 s warm; the final correction sample took 4.09 s with compiled dependencies. Earlier 2k/20k-step medians were 64,712/56,517 steps/s, p99 26.51/32.82 μs. At fixed 2k steps, 1×→10× arrivals measured 33,722→29,439 steps/s (REFRESH_V1) and 31,042→23,904 (PERSISTENT_V2). These scale figures are prior Phase I/II checkpoint measurements, not a fresh correction-commit benchmark.

### 7. Trade-Off Analysis and Scalability Limits

The single writer favors deterministic financial state transitions. Concurrent experiment runs are independent. Retained execution/order identities and simulator history can grow with run activity. Results use synthetic liquidity and an exogenous reference, not calibrated exchange data. Tournament protocol, manual screen-reader review and real-market readiness remain unverified.

The 100k-step stress processed 1,140,012 submissions and 29,664 fills; after-run heap was 298.60 MiB/512 MiB. Retained order/execution identities, expiry scans, snapshot sorting and the single writer are bottlenecks. Safe identity compaction needs proven sequencing and reconciliation; arbitrary TTL eviction could permit duplicate accounting and is not implemented.

### 8. AI Assistance Audit Log

ChatGPT assisted planning and independent high-level audits; Codex coding agents assisted implementation and verification; Deep Research and web-research tools assisted source review. The independent final audit found a real release defect: selecting `ADAPTIVE_V2` did not always load the frozen promoted parameters/options, so the application could run different behavior from the validated candidate. The correction centralizes the preset and compares default against explicit-preset replay. Other genuine AI-assisted issues and their diagnoses are recorded in `docs/AI_ASSISTANCE_LOG.md`. No owner action is claimed for work performed by an AI agent; tool-specific model identifiers are not asserted where the archived record did not preserve them.
