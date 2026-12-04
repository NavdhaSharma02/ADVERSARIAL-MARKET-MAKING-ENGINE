# Financial mathematics and accounting reference

> Phase II continuation: see [continuation guide](PHASE2_CONTINUATION.md), [task tracker](PHASE2_TASK_TRACKER.md) and [verification](PHASE2_VERIFICATION.md) for newer implementation and evidence. Earlier measurements below retain their original scope.

This is a **reference model and proposed specification**, not a claim that the implementation follows these equations. The original AS model permits signed inventory and continuous prices. The teaching ledger below instead uses long-only whole units and integer cents. Any adaptation between them must be identified in code and experiments. See [research](RESEARCH.md) for primary evidence and [the worked tutorial](MARKET_MAKING_FROM_SCRATCH.md) for intuition.

## Units before formulas

Take one unit/lot of the asset as the inventory unit and one logical simulation step as time. Prices and monetary P&L are in cents; this assumes a contract multiplier of one. For other multipliers, include them explicitly in notional, variance exposure and settlement.

| Symbol | Meaning | Unit |
|---|---|---|
| `b, a, m, r, w` | Best bid, best ask, midpoint, reservation price, proxy fair price | cents per asset unit |
| `q` | Inventory count in the original AS reference | count of standardized one-unit lots |
| `q*` | Optional long-only target inventory | same count |
| `x` | Settled cash | cents |
| `σ` | Midpoint diffusion volatility | cents/√step |
| `σ²` | Variance rate | cents²/step |
| `τ = T − t` | Remaining model horizon | steps |
| `γ > 0` | Exponential risk-aversion parameter | inverse cents |
| `k > 0` | Arrival sensitivity to quote distance | inverse cents |
| `A > 0` | Arrival intensity at zero distance | inverse steps |
| `δb, δa` | Quote distances from midpoint | cents |

Inventory q is a numerical count after fixing the lot size, not an additional physical currency dimension. If q represents shares while σ describes a contract worth a different number of shares, the formulas need a consistent rescaling. An arbitrary simulator step has no automatic wall-clock duration. Calibration on seconds cannot be inserted into a per-event model unchanged.

## AS reference and its approximation

Avellaneda–Stoikov (2008) assume a Brownian midpoint, exponential utility of terminal marked wealth, and Poisson execution rates decreasing exponentially with distance. Their equations (25)–(26) give a tractable approximate quoting rule under those assumptions.[1]

Reference processes:

```text
dm = σ dW
utility = −exp(−γ(xT + qT mT))
λb(δb) = A exp(−k δb)
λa(δa) = A exp(−k δa)
```

The Brownian increment over Δt has variance Δt, hence midpoint change variance is `σ² Δt`. The product `k δ` is dimensionless. For an intensity λ held fixed over one interval, at least one Poisson arrival has probability `1 − exp(−λ Δt)`; using `λ Δt` as a probability is only a small-interval approximation and can exceed one. Independent Bernoulli fills discard multiple arrivals and queue interactions; state that simplification if used.

Reservation price and total spread:

```text
r = m − q γ σ² τ
s = γ σ² τ + (2/γ) log(1 + γ/k)
bid_continuous = r − s/2
ask_continuous = r + s/2
```

Dimensional check: `γ σ² τ = (1/cent)(cent²/step)(step) = cent`. Also `γ/k` is dimensionless and `1/γ` is cents. Therefore r and s are prices. Changing volatility from cents to dollars without changing γ and k would make a different strategy.

This r is the frozen-inventory reservation-price reference, and the quoted spread is the paper’s approximation. It is not an exact solution of a realistic queue-aware, capital-constrained market-making problem. The reference omits transaction fees, signal alpha, discrete tick/lot constraints, jumps and adversarial execution. Those must be modeled separately; do not attribute custom gates or feature coefficients to the original paper.

### Numerical example and limits

Choose illustrative parameters, not calibrated estimates:

```text
m = 10000 cents
q = +3 units
σ = 2 cents/√step, so σ² = 4 cents²/step
γ = 0.01 /cent
k = 0.5 /cent
τ = 10 steps
```

Then `γ σ² τ = 0.4` cent and `r = 10000 − 3 × 0.4 = 9998.8`. The arrival term is `200 × log(1.02) ≈ 3.960525` cents. Total spread is `4.360525`, giving continuous bid `9996.619737` and ask `10000.980263`.

With tick size 1 cent, outward rounding gives bid 9996 and ask 10001, a 5-cent spread. If fees are 1 cent/unit per fill, a completed same-quantity round trip at those prices earns 3 cents/unit before other costs. This is conditional arithmetic, not an expected profit forecast.

For fixed other parameters, positive signed q lowers the center, larger σ or τ increases the risk term, and larger k reduces the arrival spread term. As `γ → 0`, `log(1 + γ/k)/γ → 1/k`, so spread approaches `2/k`. As `τ → 0`, the risk term vanishes but the arrival term remains. No formula here forces liquidation at T.

A long-only model cannot simply take negative q when shorting is forbidden. Replacing q with `q − q*` is a useful target-inventory heuristic, but it changes the reference objective. For the tutorial’s q=3 and target q*=2, deviation is 1, so the heuristic center is 9999.6 rather than the reference 9998.8. Apply hard cash/inventory constraints regardless of the formula.

If a signal-adjusted center is chosen, write it explicitly, for example:

```text
center = m + αproxy (w − m) + βofi normalized_OFI − (q − q*) γ σ² τ
```

Here αproxy is dimensionless; if normalized OFI is dimensionless, βofi must be cents. This is a proposed custom heuristic, not AS. Its coefficients require causal calibration and ablation. Avoid double-counting correlated book information by assuming weighted depth and OFI are independent evidence.

## Midpoint, imbalance and micro-price distinction

For a valid two-sided book:

```text
m = (b + a)/2
spread = a − b
I = Qb/(Qb + Qa)
J = (Qb − Qa)/(Qb + Qa) = 2I − 1
w = I a + (1 − I)b = m + J spread/2
```

`I ∈ [0,1]` is a bid fraction; `J ∈ [−1,1]` is signed depth imbalance. Do not confuse their ranges or thresholds. For `b=9998, a=10002, Qb=30, Qa=10`, midpoint is 10000, I=0.75, J=0.5, and w=10001. If both depths are positive, w lies between bid and ask. If total depth is zero, these ratios are undefined; return an invalid/unavailable signal or a documented fallback.

The author’s micro-price framework instead estimates conditional future-midpoint adjustments using book states such as spread and imbalance; its finite-state version requires transition estimation and convergence conditions.[3][38] The weighted midpoint above is a **proxy**, not generally that fitted estimator. No fitted transition model is asserted here. Use only past training data and inspect state coverage before claiming a calibrated micro-price.

## Event-based OFI

For successive best-book observations n−1 and n with prices `bn, an` and positive sizes `Bn, An`, Cont–Kukanov–Stoikov define the contribution:[2]

```text
en = 1[bn ≥ bn−1] Bn − 1[bn ≤ bn−1] Bn−1
     − 1[an ≤ an−1] An + 1[an ≥ an−1] An−1
OFI(window) = Σ en over events in that window
```

At unchanged prices, this reduces to `ΔB − ΔA`. Bid depth 30→35 and ask depth 10→7 gives `5 − (−3) = +8` units. If the best bid improves, use the new best-bid size as positive contribution; if it worsens, remove the old best-bid size. The formula cannot be replaced by size differences without considering price changes.

OFI has units of asset quantity. A price-impact regression `Δm = β OFI + ε` therefore has β in cents/unit if Δm is cents. The paper’s contemporaneous relation is not a causal forecast guarantee. A proposed normalized feature `OFI / depthScale` is dimensionless when depthScale uses the same quantity units, but its exact window, scale and clipping rule are custom choices. Missing book updates or unordered observations corrupt the feature.

## EWMA volatility and regime heuristics

For regular one-step observations and zero-drift approximation, a cheap variance-rate estimator is

```text
Δmn = mn − mn−1
vn = (1 − η) vn−1 + η (Δmn)²,  0 < η ≤ 1
σn = sqrt(max(vn, varianceFloor))
```

With `vn−1=4`, η=0.1 and Δmn=4 cents, vn=5.2 cents²/step and σn≈2.280351 cents/√step. This estimates a raw second moment under the one-step convention. It includes drift effects; subtract an explicitly estimated drift if a central-variance interpretation is needed. The variance floor is a numerical/model safeguard, not observed volatility.

For irregular elapsed intervals Δt, squared increments estimate integrated variance, so a per-time-rate scheme must account for Δt; do not reuse the one-step equation and label it per second. A time-decay weight might use `η(Δt)=1−exp(−Δt/decayTime)`, together with a clearly specified rate update. Δt must be strictly positive for any division by time.

For constant η in event time, historical weights decay as `(1−η)^age`; the half-life is `log(0.5)/log(1−η)` events. η=0.1 gives about 6.58 events. A proposed fast/slow variance ratio can identify stress, but thresholds, persistence and hysteresis are engineering heuristics. Require finite nonnegative inputs, denominator floors and causal state updates.

## Exact ledger and resources

Let C be cash cents, Q inventory units, P execution price cents/unit, n executed units, and F a nonnegative integer fee in cents for this fill.

```text
Buy:  C′ = C − Pn − F;  Q′ = Q + n
Sell: C′ = C + Pn − F;  Q′ = Q − n
Equity(midpoint m) = C + Qm
PnL = finalEquity − initialEquity − netExternalCashContributions
```

If assets are deposited/withdrawn, include their stated valuation in external contributions too. Track fee transfers in conservation checks: counterparties exchange the same notional and quantity, while total trader cash falls by net fees paid to the modeled venue. Rebates require an explicitly signed fee convention and a recipient ledger.

Long-only safety conditions are `Q ≥ 0`, `C ≥ 0`, `availableInventory = Q − reservedAskUnits ≥ 0`, and `availableCash = C − reservedBidCash ≥ 0`. Reserve against **all** outstanding orders and include the worst applicable fees. If a fixed minimum fee applies to each partial fill, reserving one fee per order may be insufficient. The fee contract must resolve that ambiguity.

Settlement prices and balances should use checked integer arithmetic, for example checked multiply before checked add/subtract. Validate before mutating state so overflow/rejection cannot leave half-applied transitions. Floating-point estimators must not settle fractional cents. A midpoint can be a half-cent; to represent marked equity exactly, use doubled cents:

```text
equityTimesTwo = 2C + Q(b + a)
```

Check overflow in these operations too. This display/valuation unit does not create spendable half-cents in cash.

### Fees, realized gains and liquidation

For the illustrative per-unit fee f=1, buying one at 9998 and selling one at 10002 gives `10002 − 9998 − 1 − 1 = 2` cents net. A basis-point fee uses a separately stated rounding rule, such as `ceil(P × n × feeBps / 10000)` for a nonnegative charge. Perform the division with a safe integer method or wider arithmetic; the intermediate product can overflow even if the final amount fits. Per-order, per-fill and per-unit fee rules differ under partial fills.

Realized P&L requires a cost-basis convention such as FIFO or weighted average. Equity P&L avoids pretending unmatched buys/sells form round trips, but it still depends on a valuation mark. Do not add separately reported markouts to equity P&L: they are diagnostics of the same trades, not new cash.

For final long inventory Q, executable liquidation equity is `C + Σ(levelPrice × executedQty) − liquidationFees`, consuming actual available bid depth. If the book cannot absorb Q, report residual inventory and valuation assumptions. A synthetic terminal liquidation rule may be useful for comparable experiments but must be charged consistently to all strategies and labeled synthetic.

## Markouts and selection decomposition

Let z=+1 for a maker buy and −1 for a maker sell, Pfill be execution price, mt the pre-fill reference midpoint, and mt+h the midpoint at a declared later horizon.

```text
Gross fill markout(h) = z(mt+h − Pfill)
Immediate edge       = z(mt − Pfill)
Selection component  = z(mt+h − mt)
Gross fill markout   = immediate edge + selection component
Net markout(h)       = gross fill markout(h) − F/n
```

These are cents/unit. Multiply by n before aggregating monetary totals; specify quantity-weighted versus fill-weighted averages. F/n can be fractional in a diagnostic even though paid F is integer cents.

For a buy at 9998, mt=10000, mt+h=9990: immediate edge +2, selection −10, gross markout −8, and net −9 with a 1-cent/unit fee. A negative selection component means the later midpoint moved against the maker side. A negative gross markout is stronger: the midpoint moved beyond the execution price in the wrong direction. The future mark is observable only at maturity; pending or end-censored observations must not be counted as zero or leaked into the current decision.

An imbalance-based toxicity score is not automatically VPIN, nor a calibrated probability. The primary criticism literature shows why volume/volatility controls and classification sensitivity must be considered when evaluating VPIN-style claims.[5]

## Risk and statistics that cannot be inferred from a formula

Define peak equity `Ht = max(E0,…,Et)` and drawdown cents `Dt = Ht − Et`. Maximum drawdown is max Dt. If reporting percentage drawdown, state denominator and handle nonpositive equity. A loss stop based on marked equity may trigger before liquidation P&L is known; define what the stop cancels and whether forced sales can exceed the threshold through slippage.

Inventory limits, open-order reservations, size caps, stale-data stops, finite-value checks and terminal liquidation rules are hard constraints or explicit policies. Widening a spread is not a proof of any of them. Latency makes cancellation a state transition rather than a promise that the quote disappeared immediately.

For N independent held-out scenario outcomes, a sample mean and sample standard deviation describe simulated P&L dispersion. Serially correlated fills within one run are not N independent trials. Report per-scenario seed counts and distributions before any confidence interval. Annualized Sharpe requires an explicit time scale and justified return aggregation; it should not be fabricated from arbitrary event ticks. Heavy tails and rare loss regimes can make a short Monte Carlo sample misleading.

## Implementation crosscheck

`Strategies.create`: target-relative q−50; gamma/k from StrategyParameters; effective horizon clamp(remaining/1000,.05,1) virtual steps, not total remaining session. `Simulator` updates EWMA observed midpoint variance once per completed step after the audit correction. `PublicMarket.microprice` is displayed-size weighted touch. `ToxicityMonitor` is a signed-volume/depth heuristic, not canonical CKS OFI. Quotes floor bids/ceil asks; default exchange tick/lot1 with configurable OrderBook increments. Ledger/FillProcessor use separate rounded-up per-execution fees; RiskManager reserves per-unit worst-case split fees. Money uses checked long and BigInteger intermediate arithmetic. MarkoutTracker matures10-step public marks offline and excludes terminal censoring; end inventory is marked without liquidation. Numeric regression examples and deterministic scenario/API/property tests are in TESTING.md and results/verification.json. No parity with the paper's full optimization problem is claimed.

## Sources

[1] https://math.nyu.edu/inmemoriam/avellaneda/HighFrequencyTrading.pdf — AS2008, equations 1, 12, 25–26
[2] https://arxiv.org/pdf/1011.6402 — Cont–Kukanov–Stoikov OFI paper, arXiv v3
[3] https://wwwf.imperial.ac.uk/~ajacquie/Gatheral60/Slides/Gatheral60%20-%20Stoikov.pdf — Stoikov author slides: micro-price framework
[5] https://pure.au.dk/ws/portalfiles/portal/83819068/rp13_42.pdf — Andersen–Bondarenko: Reflecting on the VPIN Dispute
[38] https://github.com/sstoikov/microprice/blob/master/Microprice%20-%20Big%20Data%20Conference.ipynb — Stoikov author implementation notebook

## Phase II foundation

Phase II attribution uses doubled cents: edge equals signed quantity × (reference2 − twice execution cents), carry equals pre-change inventory × reference change, and fees equal twice settled fees. Net equals edge plus carry minus fees. Funded carry and active carry partition carry. The public equity bridge is inventory × (reference2 mod 2) at an exact half cent. Initial funded valuation is exactly 10,000 cents per unit, so the initial bridge is zero.

## Exact-horizon economic labels

A reference in doubled cents preserves half-cent prices. For an execution of quantity `q` at price `p` cents and valid reference `m2` doubled cents, the initial reference contribution uses `q × (m2 − 2p)` for a buy and the opposite sign for a sell. Fees are actual settled fees. The economic markout requires fresh valid reference observations both before the match and exactly at the specified horizon. A missing or terminal observation is censored, never filled from a later point. This learning eligibility is independent from the exact financial attribution identity, which can use a carried reference for valuation.
