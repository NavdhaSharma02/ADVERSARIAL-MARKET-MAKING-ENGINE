# AMME core design

## Boundary and units

The core uses Java 21 and JDK classes only. No Spring, HTTP, JSON mapper, wall clock, thread pool or network client enters matching/accounting/strategy logic. All components have one writer; the API owner must serialize `Simulator.step()` and `run()` with snapshot publication. `snapshot()` returns an immutable value; it is not a synchronization primitive.

Prices and cash are **integer cents**, quantity is an integer number of units, and time is a discrete simulation step (not epoch milliseconds). `0` for a best/own quote means absent. Execution fees are integer cents, rounded up on each execution. Analytics (volatility, signed imbalance, toxicity, drawdown and ratios) are doubles; no double is used to settle money. Starting balances are 1,000,000 cents cash plus 50 units at a 10,000-cent cost/mark, initial equity 1,500,000 cents. Inventory is long-only.

## External contract

All following types are public and in `com.marketmaker.simulation`:

```java
record SimulationConfig(long seed, int steps, String strategy, String regime,
    int latencySteps, int feeBps, double volatility, int liquidity,
    boolean defenseEnabled) // static defaults()
class Simulator {
    Simulator(SimulationConfig config);
    Snapshot step();
    SimulationResult run();
    Snapshot snapshot();
    boolean finished();
}
record DepthLevel(long price, long quantity)
record TradeView(String id, long time, String side, long price, long quantity, boolean ours)
record OrderView(String id, String side, long price, long quantity, String status)
record AuditEvent(long sequence, long time, String type, String message)
```

Snapshot fields, in declaration order: `step,time,mid,bestBid,bestAsk,ourBid,ourAsk,cash,inventory,reservedCash,reservedInventory,equity,realizedPnl,unrealizedPnl,fees,drawdown,toxicity,imbalance,volatility,regime,riskStatus,fills,orders,rejections,bids,asks,trades,activeOrders,events`. These are Java records with immutable list copies. `bids/asks` contain aggregated depth including our liquidity; `activeOrders` contains only our remaining open orders; `TradeView.side` is the **aggressor** side, even when `ours=true`. `fills` counts our execution records, `orders` counts our arrival attempts, and `rejections` counts rejected attempts. Events and trades retain at most 100 entries each. `step()` after completion returns the last snapshot without changing state.

`SimulationResult(config, summary, history)` contains a JSON-compatible immutable summary map and at most 2,000 immutable sampled snapshots, including initial and terminal snapshots. No money is rescaled to dollars in these records. `run()` can continue a partially stepped simulator. Ending the simulation or Simulator.stop() cancels our remaining orders and pending intentions, releases reservations, and verifies reconciliation without silently liquidating inventory; final equity is marked to observed mid. All summary metrics derive from actual executions or observed snapshots. `sharpe` uses observed per-step equity changes divided by their sample standard deviation, times square root of observed steps; it is not annualized or a claim of statistically validated performance.

Validation: steps 10..100000, latency 0..100 steps, fee 0..100 basis points, finite volatility 0..100 cents per step, liquidity 1..1000 units. Strategies: FIXED, INVENTORY, VOLATILITY, AVELLANEDA, ADAPTIVE. Regimes: STABLE, TRENDING, MEAN_REVERTING, HIGH_VOLATILITY, LOW_LIQUIDITY, SHOCK, TOXIC, AGGRESSIVE, MIXED. Invalid input throws `IllegalArgumentException`; checked arithmetic throws `ArithmeticException` on overflow.

## Matching and execution

`ExchangeAdapter` is a synchronous exchange boundary and `MatchingEngine` is its in-memory implementation. `OrderBook` stores reverse-sorted bids and sorted asks, with insertion-ordered queues at each price and an ID lookup map. All matching uses maker price and FIFO order, including partial fills. Market orders consume finite resting quantity, then cancel the remainder; no market order rests. Limit remainders rest unless self-trade prevention canceled the incoming remainder. Crossing one's own resting order triggers STP even after earlier non-self executions. IDs cannot be reused after fills, cancellation, expiry or rejection by the book. Cancel requires matching owner. Amend is explicit cancel/replace with a fresh ID and always loses priority; invalid replacement identity leaves the old order untouched. Automatic expiry precedes matching at the same timestamp.

`FillProcessor` coordinates the ledger and risk reservations. Exact duplicate delivery does nothing; conflicting execution identity is rejected before state mutation. It validates owned side, remaining reserved size and price protection before applying accounting. The simulator emits each exchange execution once; duplicate exchange execution there is an invariant failure. Other participants' trades enter the public tape but do not change our balances.

## Accounting and independent risk

`Ledger` tracks cash, inventory, total remaining cost basis, gross realized P&L and fees. Purchases add execution notional to cost basis. Partial sales allocate `floor(totalCost * sold / inventoryBefore)` using BigInteger intermediate multiplication; closing the remaining position allocates all remaining cost. Fees are a separate expense, not capitalized. Thus an average cost fractional cent never destroys a cent of total cost basis. The identity `equity - initialEquity = realizedPnl + unrealizedPnl - fees` is exact.

`RiskManager` owns accepted-order reservations independently of strategy. Each buy reserves limit notional plus `quantity * ceil(limitPrice * feeBps / 10000)`, covering the worst case of one-unit partial fills and fee rounding. Each sell reserves units. Aggregate buys cannot take inventory beyond 200; aggregate sells cannot exceed current units; reserved cash cannot exceed settled cash. Default max order size is 20 units, max open orders 8, and admission rate 30 accepted orders per rolling 20 steps. Accepted orders release size only on their own fills, acknowledged cancel or expiry. The gate also checks 8% price collar, observation age <=50 steps, and a latched 15% drawdown circuit breaker. A strategy cannot disable this gate through defense ablation. The simulator cancels all accepted own orders once halted.

Pending quotes are **unaccepted intentions**, not exchange orders. The existing exchange orders and reservations persist during latency; fresh risk and post-only checks happen at arrival. A delayed cancellation/replacement cannot erase a fill that occurred before arrival. This model does not promise a quote will be accepted when decided. The adapter contract is synchronous; a live asynchronous adapter would need a pending-ack reservation/reconciliation state machine, which is outside this simulator.

## Strategies and public information

`PublicMarket` contains only observed mid/touch and best-level displayed quantities, EWMA volatility, displayed depth imbalance, signed-flow persistence proxy and observed mid trend. It contains no fair value, future draw, opponent label, book owner identity or random stream. Strategy additionally sees its own inventory and remaining horizon.

- FIXED quotes a constant three-cent half-spread.
- INVENTORY adds a linear inventory skew around target 50.
- VOLATILITY widens the spread with observed volatility.
- AVELLANEDA uses an integer-tick approximation to the Avellaneda–Stoikov reservation price/spread, gamma .05, arrival-depth parameter .5, effective virtual horizon, and target inventory 50. Center/spread clamps make the approximation safe under extreme synthetic observations.
- ADAPTIVE starts with that approximation and widens/reduces size with the public toxicity proxy and imbalance, plus bounded observed trend adjustment and displayed-size weighted-touch microprice center. The estimator is `(ask * bidSize + bid * askSize) / (bidSize + askSize)`, using only displayed best-level sizes. It is a one-step weighted-touch estimator, not the full Stoikov state-transition microprice.

The effective horizon is `max(.05, min(1, remainingSteps / 1000.0))` virtual diffusion steps, not the true remaining fixed deadline. Observed volatility is in cents per simulated step; this deliberately capped virtual horizon makes the risk term a bounded approximation, not the original fixed-terminal-time solution.

`StrategyParameters(riskAversion, arrivalDecay, baseSize, fixedHalfSpread)` defaults to `(.05,.5,5,3)`. Bounds are risk aversion .0001..10, arrival decay .0001..100, base size 1..20, half spread 1..100 cents, with finite doubles required. `Strategies.create(name, options, parameters)` and `Simulator(config, opponents, options, parameters)` expose explicit calibration without altering the primary API config record. Summary maps include these parameters. The independent risk gate remains enabled.

`defenseEnabled=false` disables adaptive toxicity/imbalance/size, microprice and trend adjustments. For more specific controlled ablations the optional constructor `Simulator(config, OpponentConfig, StrategyOptions)` accepts separate inventorySkew, volatilitySpread, toxicityDefense and trendAdjustment booleans. These are simulation-only extensions; the API-facing config record remains unchanged.

## Determinism, opponents and market model

A seed splits independent price, external liquidity and opposing-flow random streams. Strategy actions never consume those streams. Exogenous price draws, displayed liquidity draws and random opponent draws remain common for the same configuration/seed across strategies; realized execution and public tape naturally respond to strategy orders. No fill probability oracle bypasses queues.

Each step: expire orders; evolve a bounded latent fair price; cancel/replenish finite five-level external depth; measure public book; update risk; deliver due replacements; decide new quotes every five steps; deliver zero-latency intentions; apply opposing orders through the same book; remeasure public observations; update drawdown/circuit; reconcile. Replenishing external depth can execute against stale own quotes, so latency has adverse-selection exposure. External depth replenishes every step and loses its own priority; our orders persist until replacement, fill or 40-step expiry. A stable-price own order at the same level can therefore move ahead of external replenishment. This stylized liquidity policy must be considered when interpreting results.

The seven required opposing roles are NOISE, MOMENTUM, CONTRARIAN, INFORMED, SWEEPER, COMPETING_MARKET_MAKER and REGIME_SWITCHER. Additional SPOOFER and QUOTE_STUFFER policies are also implemented. NOISE produces random flow; INFORMED uses latent fair only environment-side; MOMENTUM follows public trend; CONTRARIAN leans toward the starting-price anchor; SWEEPER sends larger finite orders; SPOOFER displays/cancels liquidity (actual crossings still execute); QUOTE_STUFFER sends four market-order bursts. COMPETING_MARKET_MAKER maintains dynamic two-sided, finite resting quotes with a public-trend center adjustment and 12-step expiry, cancel/replacing only its own orders. It uses the same price/FIFO queues and post-only touch constraints as our maker; no priority shortcut exists. REGIME_SWITCHER cycles persistent 25-step phases of noise, momentum and informed flow, with seeded quantities and noise directions. `OpponentConfig` accepts a nonnegative weight map over any/all nine behaviors and a quantity multiplier in (0,10]; empty weights selects regime-driven behavior. The default MIXED benchmark cycles through the nine behavior blocks and eight market-regime blocks. These labels describe synthetic policies, not calibrated reproductions of exchange abuse. The dedicated ToxicityMonitor combines EWMA signed executed volume, price/flow agreement, depth depletion and arrival anomalies. It exposes evidence, not true behavior labels. Offline informed-label confusion counts and ten-step censored markouts are separate diagnostics.

Stable is driftless diffusion; trending adds drift; mean reversion pulls to the starting price; high volatility triples diffusion; low liquidity quarters displayed size; shock adds periodic signed jumps; toxic favors informed flow; aggressive uses sweeps/bursts; mixed sequences conditions. All depend on the configured seed, volatility, liquidity and latency. Conditional strategy effects on the public mid can alter informed/momentum choices despite common exogenous randomness; comparing seeds is necessary, and identical realized paths are not promised.

## Verified research and implementation references

Read on 2026-12-04:

1. [Avellaneda & Stoikov, High-frequency trading in a limit order book (2008), NYU author-hosted PDF](https://math.nyu.edu/inmemoriam/avellaneda/HighFrequencyTrading.pdf). Source for inventory-sensitive reservation price and diffusion/arrival-intensity optimal-quote approximation. This discrete finite FIFO simulator is an explicit extension/approximation, not a literal implementation of all paper assumptions or an optimality proof.
2. [Coinbase Exchange matching engine documentation](https://docs.cdp.coinbase.com/exchange/concepts/matching-engine). Source for price-time execution, maker-price execution and explicit STP handling. Our incoming-remainder cancellation policy is documented rather than claiming every exchange's default.
3. [Coinbase Markets trading rules, matching engine and order priority](https://www.coinbase.com/legal/trading_rules). Supports price/display/time priority; our simulator has no hidden quantity or auction mode.
4. [Interactive Brokers P&L calculations](https://www.interactivebrokers.com/support/faq/articles/30140818), [position/cost calculation](https://www.interactivebrokers.com/support/faq/content/position-values-calculated-312509667). Reference for average-cost inventory and marked unrealized P&L. Our explicit separate-fee convention and integer residual allocation are specified above.
5. [jqwik property annotations](https://github.com/jqwik-team/jqwik/blob/main/documentation/src/docs/include/writing-properties.md), checked with Context7; exact 1.10.2 docs were unavailable there, so current official repository docs were served. Actual tests compiled and ran against parent's pinned 1.10.2 dependency.

## Limitations and honest interpretation

This is a single-asset long-only synthetic model with regular depth replenishment, discrete latency, no hidden orders, venue routing, financing, funding, cross-asset hedging, exchange downtime or asynchronous acknowledgment. It is not live trading software. Adaptive parameters are transparent fixed heuristics; they are not trained or tuned on held-out data. No claim of profitable generalization follows from simulator returns. The assessment runner should evaluate multiple untouched seeds, regimes, opponent mixtures and cost/latency stresses and compare all baselines/ablations, reporting losses and worst cases as well as means.

## Integration audit updates
The parent added explicit outstanding/position-notional admission caps, passive-sell settlement overflow guards, aggregate-level overflow preflight, monotone book timestamps, configurable tick/lot admission, once-per-step volatility, undefined-ratio nulls, fee/latency/depth buffers, outward quote rounding, dedicated public toxicity evidence and offline matured markouts. See INVARIANTS/AI_ASSISTANCE_LOG for genuine counterexamples and regression names. API history is separately downsampled/capped400 and compacted; core result history remains at most2,000. Final actual evidence supersedes the worker's initial scoped test count.
