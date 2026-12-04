# Risk management and accounting

> Phase II continuation: see [continuation guide](PHASE2_CONTINUATION.md), [task tracker](PHASE2_TASK_TRACKER.md) and [verification](PHASE2_VERIFICATION.md) for newer implementation and evidence. Earlier measurements below retain their original scope.

A strategy proposes; the independent gate authorizes. This protects against buggy strategy code as well as adverse market conditions. `Simulator.admit` always calls RiskManager before submission, and FillProcessor accepts only owned fills covered by a reservation. Strategy ablations cannot disable the gate.

Default limits:200 inventory units,20/order,8 open orders,30 accepted admissions per20 steps,50-step maximum observation age,8% quote collar,15% latched drawdown breaker,500,000 cents outstanding gross order notional,2,500,000 cents proposed worst-case position notional. Sell inventory is fully funded, no short selling or borrowing. Configurable Limits are a core constructor boundary; the dashboard displays defaults but does not allow casually disabling them.

Worst-case buy inventory is current inventory+all outstanding buys, without assuming sells will fill. Worst-case cash subtracts all buy principal and conservative split-fill fees. A buy10 at100 with1bp fees reserves1000+10×ceil(100/10000)=1010 cents: ten one-unit executions can each cost a cent even when one full fill costs only a cent. Sell units are reserved separately. Acknowledged cancellation/expiry releases reservations; a cancellation intention in transit does not. Outstanding notional includes both sides. The proposed position-notional gate uses the current mark; it cannot guarantee a currency valuation ceiling against exogenous price jumps in already-held inventory. Quantity ceilings remain the hard exposure invariant.

Ledger holds cash, units, aggregate remaining average-cost basis, gross realized P&L and fees. Initial inventory is costed at the starting price. Sell allocations floor the proportional basis with a BigInteger intermediate and allocate every residual cent on final close. Equity=cash+units×mark; unrealized=units×mark−remainingBasis; exact identity is `equity−initialEquity=realized+unrealized−fees`. No assumed round trip is invented. Terminal inventory is marked, not freely liquidated; realized P&L and marked equity differ.

Duplicate execution IDs with identical content are no-ops; conflicting same-ID content rejects before mutation. Ledger computes next values before assignment. Extreme sell proceeds are rejected at admission when passive maker settlement would overflow cash. This guarantee assumes our accepted orders are passive, as enforced in the simulator. A future asynchronous or aggressive exchange adapter needs pre-trade settlement representability, pending-ack capital and durable reconciliation; current code cannot roll back an execution at a remote venue.

The circuit breaker latches after peak-to-current marked equity drawdown reaches15%, cancels accepted orders and clears intentions. It stops new exposure but cannot undo prior loss or guarantee a15% realized liquidation loss. API stop preserves an inspectable paused market state; reset discards the local run. Neither is a real-exchange emergency cancellation protocol. End-of-duration core shutdown does cancel/reconcile owned orders.

RiskManagerTest covers outstanding inventory/cash, sell availability, rate/stale/circuit checks, explicit notional caps and extreme settlement overflow. FillProcessorTest exercises duplicate/conflicting/overfill reports. LedgerTest and jqwik verify cost allocation and exact reconciliation. INVARIANTS.md distinguishes architecture assumptions from empirically exercised properties.

## Phase II foundation

The position-notional cap gates exposure-increasing buy admissions at the current mark. A price increase can breach it without an admission. The new test covers the breach and a subsequent valid funded sell.

Candidate quote reasons are decision diagnostics. They do not replace the independent gate. A delayed intention still meets the current observation, touch, age, reservation and risk checks at admission. Working-order ages shown in the dashboard are derived from the local simulator’s fixed 40-step order expiry. A circuit breaker cancels eligible outstanding orders and stops prohibited exposure; marked inventory can still lose value after the breaker trips.
