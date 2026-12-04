# Problem 3 — Adversarial Market-Making Agent

Candidate Name: Aayush Dwivedi
Institution: VIT Vellore
Roll Identifier: 24BCT0058
GitHub Repository Link: https://github.com/NavdhaSharma02/ADVERSARIAL-MARKET-MAKING-ENGINE
Target Commit Hash: Supply the frozen submission SHA separately. Simulation experiments used source checkpoint `4ad092446c52366d32926389a7c2441a603e77c5`.

A commit cannot contain its own final SHA without changing it. The source checkpoint above identifies the experiment implementation, not the final submission commit. No repository access or official submission is asserted.

### 1. Problem Definition

A market maker provides bid and ask liquidity while managing inventory and the risk that informed order flow trades against stale prices. Spread income must be assessed alongside fees, inventory exposure and adverse selection. This project evaluates those trade-offs in a deterministic synthetic market.

### 2. Solution Approach with Use Case

Run `make run` for a deterministic sample and invariant checks. The laboratory configures strategies, market regimes, costs, latency and opponents. A funded risk gate controls orders before exchange admission. The historical adaptive strategy remains the control. Two experimental candidates use directional risk and eligible economic markouts. The official tournament protocol has not been supplied.

### 3. User Interface Design

A Next.js terminal provides seven views for live market data, strategy configuration, adversarial signals, risk, analytics and replay. REST and bounded SSE publish engine data. Exact attribution and reference freshness are displayed, with saved experimental comparisons clearly identified as synthetic.

### 4. System Architecture and Technical Approach

A framework-independent Java 21 core uses ordered price levels and FIFO queues for matching. Checked integer cents and doubled-cent references support settlement and exact attribution. A single writer sequences events. Candidate A combines inventory skew, volatility, fees, latency and directional flow. Candidate B uses causally matured per-side economic outcomes. Invalid or unavailable exact-horizon references are censored. Public and synthetic exogenous valuation channels reconcile independently.

### 5. Invariants, Concurrency and Edge Conditions

An independent gate reserves cash and inventory for outstanding orders. Execution IDs prevent duplicate accounting. Delayed intentions are checked against current reference validity, passivity and risk. Queue preservation retains priority only for surviving quantity. Unit, property, integration and replay tests cover lifecycle, accounting, reference eligibility and determinism. The current core run reported 75 tests without failures, errors or skips. These checks are not a formal proof.

### 6. Empirical Benchmarks and Performance Metrics

On 30 validation seeds, nine synthetic regimes and two liquidity models, each policy had 540 runs. Mean exogenous P&L was −50.67 currency units for control, 2.11 for candidate A and −10.14 for candidate B. Public net execution contribution averaged 15.52, 8.36 and 8.76 respectively. Both candidates failed the predeclared execution-contribution floor, so control was retained and final seeds were not accessed. An empty Maven distribution and artifact cache ran `make run` in 78.03 seconds and the warm repeat in 22.84 seconds, with Java 21 preinstalled. Raw results and environment assumptions are preserved.

### 7. Trade-Off Analysis and Scalability Limits

The single writer favors reproducibility. Actual arrival-intensity experiments increase events per step independently of duration. At 10× arrivals, persistent liquidity measured a median 23,904 simulation steps per second on the tested host. Retained order and execution identities grow with activity. Synthetic liquidity, uncalibrated market assumptions and missing tournament specifications limit external conclusions.

### 8. AI Assistance Audit Log

Codex assisted design, implementation, research, testing and documentation. Review found that due acknowledgements could follow random opposing flow in an experimental scheduler; the scheduler was corrected and screening rerun. The Phase III release pass also identified a container DNS limitation and a test-network alias mismatch; these were isolated to verification setup, corrected using host-network image builds and a service alias, then Docker Compose browser workflows passed. The audit log distinguishes AI-performed work from personal owner review; no owner review is asserted here.
