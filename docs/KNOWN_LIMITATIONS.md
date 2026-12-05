# Known limitations and boundaries

> Phase II continuation: see [continuation guide](PHASE2_CONTINUATION.md), [task tracker](PHASE2_TASK_TRACKER.md) and [verification](PHASE2_VERIFICATION.md) for newer implementation and evidence. Earlier measurements below retain their original scope.

## External blockers
- Official Yubi tournament protocol, asset constraints, fees, sequencing, recovery, evaluation data and sandbox access are absent. A local exchange adapter is implemented; tournament compatibility is **unverified**.
- The PDF says Sunday17:00 IST without a calendar date. Confirm with the coordinator. Repository origin is under NavdhaSharma02; candidate ownership/reviewer access and the final frozen SHA require human confirmation. No push is performed.
- A self-contained commit cannot ordinarily embed its own final SHA. SUBMISSION records a clearly identified reviewed base; send the actual final hash separately, following coordinator instructions.

## Financial model
One asset, integer-cent prices and whole lots, long-only/no borrowing. Initial50 units are funded/costed at100, so market drift alone changes P&L. All average excess outcomes versus funded buy-and-hold in the measured matrix are negative. Adaptive average gains do not establish real-market alpha. No calibrated historical market data or official scoring is available.

Liquidity is finite per book/order and fills obey actual queues, but LP depth is replenished each step and counterparty capital accounts are not globally modeled. The finite configured duration bounds generated liquidity, but this is a stylized supply process rather than calibrated market fairness. Refreshed LP orders lose priority; our orders can move ahead of refreshed depth. The competing maker has no explicit placement latency while our latency is configurable. These asymmetries are documented adversarial/simulation assumptions and need further refresh/latency sensitivity experiments before economic conclusions beyond this model.

AS is a bounded target-inventory/effective-horizon approximation, not an optimal policy for a finite FIFO book. Gamma/k grid search is tiny and not structural intensity calibration. Weighted touch is not full transition microprice; signed-volume/depth toxicity is not canonical CKS OFI/VPIN or a probability of manipulation. Detection ground truth labels only INFORMED synthetic steps; this is not a validated live detector. Only combined/feature ablations and recorded scenarios support claims.

Final inventory is marked to observed mid, not executable liquidation. Drawdown breaker stops new exposure/cancels but cannot undo losses in held units. Notional limits protect admission at the current mark; price jumps can change already-held notional. Risk settlement assumes our orders are passive at maker price; remote/aggressive adapters need stronger pre-settlement checks and reconciliation.

## Systems and verification
The core is single-writer and not thread-safe for arbitrary callers. No durable event store, crash recovery, asynchronous exchange acknowledgement/reconnect or historical-data adapter is implemented. Replay regenerates a seeded local simulation; exported dashboard observations are not an arbitrary exchange input log. Recent audit/trades and UI/core histories are bounded and can omit older intermediate events. Terminal lifecycle is recorded in results/audit/tombstones, not persisted as a production state database.

Historical order/execution IDs are retained to preserve duplicate protection; memory grows with activity. The100k filled stress is bounded-duration evidence, not unlimited operation. Scale results measure10× run length, not10× live order count or arrival-rate capacity. Allocation/profile observations suggest work to investigate; no unmeasured speedup or causal bottleneck claim is made.

HTTP defaults to trusted loopback/Compose local ports, with no authentication/TLS/hostile multi-tenant controls. SSE clients/comparison are bounded, but executor command queue and OS scheduling are not formally capacity-bounded under an intentional HTTP flood. Slow consumers skip publications. Disabling Next compression is a local streaming trade-off. Dashboard processing can contend for host CPU even though it cannot mutate/block the financial owner through a shared lock.

Benchmarks are from a shared Ryzen5600H/Linux host, not CPU-pinned isolated hardware. JMH warm-ups/forks and raw data reduce measurement error, but timing varies with JIT, GC and load. Per-step percentiles include snapshot/assertion/allocation work and timer overhead. Heap-after-run is not peak heap; sampled JFR allocations are estimates. The equity-change Sharpe-like statistic is not annualized percentage-return Sharpe. No variance/no denominator is null. Java/container installation and Docker image pulls are excluded from the core cold-build timing and explicitly stated as prerequisites.

Browser tests/axe and actual desktop/mobile screenshots are preserved; they do not replace manual screen-reader testing or demonstrate every accessibility criterion. No prior visual baseline exists, so regression comparison is INCONCLUSIVE. Frontend view code is large and could be split into stable components. CI is configured but not remotely executed in this session. Docker execution is verified only by actual build/start/smoke/browser evidence. No real-account connection, production usage or security certification is claimed.

## Phase II foundation

The Phase II foundation does not complete candidate selection, persistent liquidity, economic quote outcomes or new dashboard views. One-sided public marks carry their last observable value and are flagged invalid for new quoting.

## Phase II continuation limitations

The experimental candidates did not meet the public execution-contribution validation gate. The final evaluation split remains reserved, and there is no promoted candidate. Results use synthetic exogenous prices and model-specific liquidity rather than calibrated historical data. The dashboard exposes candidate parameters, reference and attribution summaries, and now exposes external-liquidity settings, working-order ages, estimator buckets and configurable competing-maker placement and cancellation latency. Candidate-side quote omissions expose the specific price, size, inventory, reference or spread rule; legacy strategy adapters expose a generic omission reason. Raw research records provide more detail than the visualizations. Identity and quote-outcome histories can grow with activity. Tests and repeated simulations give empirical evidence rather than formal verification.

## Phase III measured limitations

- The held-out relative promotion does not establish absolute profit: ADAPTIVE_V2 mean exogenous P&L was negative and its 95% CI lay below zero.
- Positive paired advantage is concentrated in the synthetic TRENDING regime (>70%); broad generalization is restricted.
- Public and exogenous references yield different execution-contribution interpretations. The exogenous price is generated by the simulator and is not proven real-market fair value.
- No official Yubi tournament protocol, venue fee/latency rules, deadline/timezone or external submission status was available for verification.
- Browser QA found no automated axe violations, but no manual screen reader audit or visual regression baseline was performed.
- No guarantee of owner mastery or personal review follows from AI-agent implementation and verification logs.


## Current Orchid release limits

The current release changes presentation and preset-identification UI only; it does not address the quantitative limitations below. The trading environment and exogenous valuation series are synthetic. ADAPTIVE_V2 was promoted only relative to synthetic control; absolute exogenous P&L was negative, with more than 70% of positive paired advantage in TRENDING. Official Yubi tournament adapter specifications are unavailable, so compatibility is unverified. The assessment PDF gives Sunday 5:00 PM IST without a calendar date; no coordinator confirmation was supplied. Configured Git remote does not prove reviewer access. Manual screen-reader verification and a visual-regression baseline were not performed. `sloplint --render` could not run its render subcheck because the skill tool's optional `puppeteer-core` dependency was unavailable; actual Playwright/axe browser QA did pass.
