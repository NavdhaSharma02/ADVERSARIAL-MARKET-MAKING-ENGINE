# Implementation walkthrough

> Phase II continuation: see [continuation guide](PHASE2_CONTINUATION.md), [task tracker](PHASE2_TASK_TRACKER.md) and [verification](PHASE2_VERIFICATION.md) for newer implementation and evidence. Earlier measurements below retain their original scope.

Read MARKET_MAKING_FROM_SCRATCH first. Then run `make run` and open results/sample.json. Numbers in this walkthrough are a hand-worked example, not a claim about a particular random seed.

## One event through the system
1. `Simulator.step` advances virtual time. External asks/bids are submitted to `MatchingEngine`, whose `OrderBook.submit` executes crossings at resting maker prices and FIFO order. No probability shortcut creates fills.
2. `measureBook` observes only displayed prices/quantities. The previous completed step's online estimates and the current touch form `PublicMarket`. Weighted touch of bid9998 size90 and ask10002 size10 is10001.6, because abundant bids make an upward next move more plausible; it is a heuristic, not the full transition microprice model.
3. `Strategies.create` returns a strategy lambda. Its quote uses public state, our inventory, parameters and an effective remaining horizon. It returns prices/quantity only. The simulator puts it in a pending-intention queue with a due step. It cannot reserve money itself.
4. At arrival, `deliver` cancels previous accepted orders and acknowledges their reservations. `admit` checks post-only against current book and calls `RiskManager.reserve`. If a buy5 at9998 needs49,990 principal plus conservative fees and available cash is insufficient after other buys, admission fails; the strategy cannot override it.
5. Accepted orders rest in the same book as other agents. Suppose another participant sells2 into our bid9998. `consume` receives an Execution with maker/taker IDs. `FillProcessor` identifies our BUY side, checks the remaining reservation and price bound, computes fees, and passes an idempotent Fill to Ledger.
6. With initial1,000,000 cash, buying2 costs19,996 plus the modeled fee. Inventory rises from50 to52; remaining buy reservation covers3 units. Realized P&L does not increase merely because inventory was purchased. The average-cost pool increases by purchase notional, fees are recorded separately, and equity marks all52 units to observed midpoint.
7. The public tape informs `ToxicityMonitor`; it combines directional traded volume, price/flow agreement, liquidity depletion and arrival anomaly. The score may widen/reduce the next adaptive quote but is not a probability that a trader is malicious. Ground-truth informed labels go only to offline confusion counters.
8. A fill's10-step markout enters `MarkoutTracker` and matures only after a later public midpoint. A buy9998 marked9990 has−8 gross cents/unit before fees. Pending terminal fills are censored, never filled with zero future returns.
9. `verify` checks book structure, ledger identity and reservation/book equality. A terminal step cancels accepted orders, releases reservations and leaves inventory marked; there is no free closing fill.
10. `buildSnapshot` copies public/own views. The CLI saves deterministic summaries. Optional `SimulationService` publishes immutable latest state; the separate SSE path feeds Next charts. React formats cents as major currency units and drawdown fractions as percentages. UI P&L subtracts fees.

## Debugging a discrepancy
Start with the execution ID, not the chart. Inspect order submission and FIFO sequence, then FillProcessor's duplicate map, risk reservation, ledger cost/cash/fees, and finally DTO formatting. Use a tiny deterministic regression with independently computed expected balances. A chart mismatch may be a units bug even when the ledger is correct; this happened during integration and is documented in AI_ASSISTANCE_LOG.

The audit journal is bounded and not a durable event store. Seed/config/options replay regenerates local runs; an exported UI snapshot is not a full input-log replay for arbitrary external exchanges. Historical CSV and tournament adapters remain extension work. See the map and limitations before claiming more.

## Phase II foundation

OrderBook.amend rejects expired original or replacement before cancellation. Simulator.submit takes its pre-match reference before the exchange mutates the book, applies settlement through FillProcessor and updates both attribution channels. The final summary exposes the reference and exact attribution.
