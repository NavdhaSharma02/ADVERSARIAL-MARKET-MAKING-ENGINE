# Core invariants and validation

## Book

1. Remaining quantity is positive and no greater than admitted quantity.
2. Each live ID is present exactly once in the price-level queues and lookup map, with the correct side and price.
3. Entry sequence is strictly increasing inside each FIFO price queue.
4. Best bid is strictly less than best ask whenever both exist.
5. Every execution has positive quantity, maker execution price, distinct owners and conserves maker/taker quantity.
6. An ID is never reusable. Cancel is owner-authorized. Replacement always receives new priority. A market remainder never rests.

`OrderBook.verify()` checks 1–4 after every simulator step. Tests exercise 5–6, partial fills, price levels, expiry, STP and invalid amendments.

## Ledger

Cash, inventory and cost basis never become negative. Zero inventory implies zero cost basis. Duplicate fill identity with the exact same content is idempotent; conflicting content is rejected. Invalid fills and checked-arithmetic failures do not partially mutate balances. For every positive mark:

```
equity = cash + inventory * mark
unrealized = inventory * mark - remainingCostBasis
equity - initialEquity = realized + unrealized - fees
```

`Ledger.verify()` checks this exact integer identity every simulator step and at final reconciliation. Proportional cost allocation uses BigInteger multiplication/division with exact long conversion; the final disposal releases every residual cent of basis. Net realized result is gross realized less separately reported fees, not the `realizedPnl` field alone.

## Risk and execution

All own accepted open orders must have an exactly matching side, limit price and remaining-quantity reservation. No orphan reservations or unreserved live own orders are allowed. Reserved cash <= settled cash; reserved sell units <= inventory; inventory + reserved buy units <=200. Buy reserves cover unit-by-unit fee rounding, even for partial execution. FillProcessor rejects mismatched side/quantity/limit protection and makes repeated delivery idempotent across ledger and reservations. The latched drawdown circuit clears no state until cancellation; simulator cancellation releases reservations immediately because its exchange port is synchronous.

`RiskManager.verify()` compares the entire own book against reservation records every step. Finalization cancels own orders, drops unaccepted future intentions, then checks book, ledger and risk again. It marks residual inventory; it does not create a fictitious terminal fill.

## Replay, information and bounded views

Same seed/config/options yields equal initial state, step snapshots, sampled history and summary. Price, flow and external-liquidity streams are separate from strategy decisions. Strategies only receive PublicMarket, own inventory and remaining horizon. All views are immutable copies. Latest events/trades are bounded at 100, depth at five levels per side, and history at 2,000 samples including endpoints. `step()` after finished is a no-op.

## Test evidence

Tests are under the corresponding `src/test/java/com/marketmaker` packages and include JUnit examples plus jqwik properties with fixed reproducible seeds. Property checks cover average-cost round trips/idempotency (300 cases), FIFO matching/quantity conservation (250 cases), and seed/latency-stressed full-run reconciliation (40 cases). Integration examples compare incrementally stepped and batch replay, all 45 strategy/regime combinations, every explicitly selected opposing behavior, defense/feature ablations, bounded history and immutable views.

The final implementation report records the actual Maven result and separate 100,000-step upper-bound stress outcome. These checks establish the tested invariants within this model; they do not prove completeness or financial validity.

## Actual verification on 2026-12-04

`JAVA_HOME=/home/aayushdwivedi/.local/share/jdks/jdk-21.0.12.1+1 ./mvnw -Dmaven.repo.local=/tmp/amme-m2 test -q` completed with **26 test methods, 0 failures, 0 errors, 0 skipped**, including 590 generated jqwik cases. A separate 45-combination run (five strategies by nine regimes), 1,000 steps each at seed 42, also completed with invariant verification enabled every step.

An upper-bound run used seed Long.MIN_VALUE, 100,000 steps, ADAPTIVE/MIXED, latency 100, fee 100 bps, volatility 100, liquidity 1000, and a 512 MB heap. It completed, retained 1,962 history snapshots, and reconciled. All 280 own arrival attempts were rejected and there were no own fills: latency exceeded maximum observation age (and stale post-only quotes can reject first). The drawdown circuit latched from the initial inventory mark. Ending P&L in that run was entirely unrealized initial-inventory marking; it is not market-making revenue. An already-latched circuit cannot prevent further marked losses on residual inventory. This stress establishes completion/bounds rather than execution-volume capacity or profitability.

Self-review using the agent-self-evaluation skill: accuracy 4/5 (exact tests pass; synthetic fill realism remains bounded by documented depth replenishment), completeness 4/5 (core contract and required policies implemented; parent owns calibration/evaluation integration), clarity 4/5 (units and approximations explicit; public records and dense simulation flow still merit reviewer attention), actionability 5/5 (scoped commit with reproducible command), conciseness 4/5 (design document intentionally includes research and integration contract). Overall 4.2/5; no critical issues identified. Highest-value improvement is broader held-out mixtures/seeds in the parent evaluation harness, followed by external market-data calibration before drawing financial conclusions. The user should be able to reproduce these checks from the scoped commit.
