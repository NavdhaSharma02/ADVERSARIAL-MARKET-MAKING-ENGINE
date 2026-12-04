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

### 5. Invariants, Concurrency and Edge Conditions

The independent risk gate accounts for outstanding reservations; execution IDs prevent duplicate ledger application. Matching, lifecycle, attribution and deterministic replay are covered by 79 Java test methods and 890 generated jqwik checks. Validation and final runs reconcile both attribution channels exactly. These are automated checks, not formal proof.

### 6. Empirical Benchmarks and Performance Metrics

Under the frozen Phase III protocol, ADAPTIVE_V2 was promoted relative to ADAPTIVE_CONTROL after one held-out run on 100 seed blocks. Mean exogenous P&L was −4,870.72 cents/run (95% CI −5,934.96 to −3,813.74); control was −14,017.92. Paired improvement was +9,147.19 cents (95% CI +9,034.00 to +9,263.06). Both absolute means are negative, so profitability is not established. Public execution contribution was 2.5158 versus 2.1244 cents/unit; exogenous contribution was −1.8453 versus −1.8195. TRENDING accounts for more than 70% of positive paired advantage, restricting generalization.

### 7. Trade-Off Analysis and Scalability Limits

The single writer favors deterministic financial state transitions. Concurrent experiment runs are independent. Retained execution/order identities and simulator history can grow with run activity. Results use synthetic liquidity and an exogenous reference, not calibrated exchange data. Tournament protocol, manual screen-reader review and real-market readiness remain unverified.

### 8. AI Assistance Audit Log

AI tools assisted research, planning, implementation, tests, analysis and documentation; the detailed log distinguishes agent-performed work from owner review. Independent checks found a Phase III JSON normalization issue and a missing import in experiment-analysis scripts; both were corrected before accepted analysis. Browser QA also exposed an exact-label selector mismatch, corrected before the passing run. Prior engineering logs document the scheduler acknowledgement defect and its regression. No personal owner verification is claimed for work performed by an agent.
