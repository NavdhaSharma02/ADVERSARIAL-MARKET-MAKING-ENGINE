# Problem 3 — Adversarial Market-Making Agent

Candidate Name: NAVDHA SHARMA
Institution: VIT Vellore
Roll Identifier: 23BCT0133
GitHub Repository Link: https://github.com/NavdhaSharma02/ADVERSARIAL-MARKET-MAKING-ENGINE  
Target Commit Hash: frozen local SHA supplied separately in `deliverables/FINAL_GIT_INFO.txt`; the coordinator’s self-hash convention is unconfirmed.

This project is the Adversarial Market-Making Engine, an independent simulation-only market-making research terminal. AMME remains its repository acronym in Java package names and historical evidence.

### 1. Problem Definition

A market maker posts bids and asks to earn spread while controlling inventory, transaction costs and adverse selection from informed flow. A strategy can show positive portfolio P&L from a favorable price path while losing money on its executions. I evaluate both execution contribution and marked portfolio outcomes in a deterministic synthetic market, without claiming real-market profitability.

### 2. Solution Approach with Use Case

The user runs a seeded simulation or compares strategies under common market settings. A FIFO exchange matches finite orders; the strategy receives public observations; an independent gate reserves cash and inventory before admission; idempotent fills update the ledger and both attribution channels. The local adapter is complete. Tournament compatibility is unverified because official protocol details were not supplied.

### 3. User Interface Design

The responsive Next.js terminal presents trading overview, market depth, strategy settings, adverse-flow evidence, risk, benchmark analytics, and event replay. REST supplies controls and saved data; SSE publishes actual engine state. Simulation-only status and missing-data states are explicit. The UI cannot authorize financial transitions.

### 4. System Architecture and Technical Approach

Java 21 owns deterministic single-writer event processing. Integer cents and checked arithmetic protect cash/fees; doubled cents represent half-cent reference prices. Ordered price levels, per-level FIFO queues, and indexed order IDs support price-time matching. Public weighted-touch estimates fair value; EWMA estimates volatility; signed flow, depth and exact-horizon markouts inform interpretable defenses. FIXED, INVENTORY, VOLATILITY and AVELLANEDA are baselines. ADAPTIVE_CONTROL is preserved, ADAPTIVE_FIXED corrects quantity composition, and ADAPTIVE_V2/ADAPTIVE_SIDE_AWARE remain selectable. The selected application default is frozen `PHASE3_PROMOTED_ADAPTIVE_V2`.

### 5. Invariants, Concurrency and Edge Conditions

Tests cover FIFO, partial fills, cancellation/amendment, self-trade prevention, risk reservations, overflow, duplicate executions, exact attribution and same-seed replay. The current run passed 86 Java test methods and 890 generated property checks, with no failures, errors or skips. Each run has one financial-state writer; HTTP/SSE readers consume immutable publications. This is automated verification, not formal proof.

### 6. Empirical Benchmarks and Performance Metrics

The predeclared Phase III evaluation selected ADAPTIVE_V2 relative to synthetic ADAPTIVE_CONTROL after one held-out run across 100 seed blocks. Mean exogenous P&L was −4,870.72 cents/run (95% interval −5,934.96 to −3,813.74), versus −14,017.92 for control; paired improvement was +9,147.19 (95% interval +9,034.00 to +9,263.06). Both absolute means were negative, so profitability is not established. Public execution contribution/unit was 2.5158¢ versus 2.1244¢; exogenous contribution/unit was −1.8453¢ versus −1.8195¢. TRENDING accounts for over 70% of the positive paired advantage. These are synthetic results, not live trading returns.

The recorded environment was Linux amd64, Java 21.0.12.1+1, Ryzen 5 5600H/12 logical CPUs and a 512 MiB heap. The latest sample command completed in 3.125 s with dependencies cached, against a 180-second limit. Earlier clean-checkout timings and fixed-duration arrival scaling are recorded in the release verification; at 10× arrivals, throughput was 29,439 steps/s under REFRESH_V1 and 23,904 under PERSISTENT_V2. These are synthetic system measurements, not market-performance claims.

### 7. Trade-Off Analysis and Scalability Limits

The single writer favors determinism over parallel mutation; independent runs can be parallelized. A 100,000-step stress processed 1,140,012 submissions and 29,664 fills, with 298.60 MiB after-run heap under a 512 MiB limit. Retained identity maps, expiry scans, snapshot sorting and the single writer are measured constraints. Arbitrary identity eviction is unsafe because it could permit duplicate accounting. The simulator is stylized and not calibrated to a venue.

### 8. AI Assistance Audit Log

Codex in T3 Code assisted planning, coding, testing and documentation; earlier records disclose Deep Research, web research and independent AI audits. This final presentation pass used the available Codex model and the humanizer and hallmark skills for prose and UI review. A real audit found that the default ADAPTIVE_V2 path did not consistently load the frozen parameters/options; the fix centralized the preset and added default-versus-explicit replay checks. Other reproduced issues and fixes are listed in `docs/AI_ASSISTANCE_LOG.md`. AI-run checks are not presented as personal owner verification.
