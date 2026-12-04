# Tournament integration boundary

> Phase II continuation: see [continuation guide](PHASE2_CONTINUATION.md), [task tracker](PHASE2_TASK_TRACKER.md) and [verification](PHASE2_VERIFICATION.md) for newer implementation and evidence. Earlier measurements below retain their original scope.

**Local simulator only; verified Yubi tournament compatibility is BLOCKED.** The complete assessment supplies no API, schema, instrument, event sequencing or matching rules. Its tournament bonus does not define an implementation protocol. Do not send any real-money orders.

The adapter boundary must normalize public snapshots/events, order submission/cancellation, execution reports, sequence and virtual/exchange time, tick/lot constraints, error recovery and reconciliation. The local adapter delegates matching to the same finite FIFO book used in tests. Core strategies receive public observations and inventory, never opposing-agent identity or latent future price. An official adapter must preserve the independent risk gate and idempotent ledger even if messages duplicate or arrive late.

Integration checklist:
1. Obtain coordinator protocol, sandbox endpoint and rules in writing, including deadline calendar date.
2. Map monetary units, tick/lot, asset ID, minimum/maximum order and notional, fees and rounding.
3. Confirm funding, initial inventory, shorting, leverage, position/drawdown limits and scoring.
4. Implement sequence numbers, exchange timestamps, snapshot recovery and gap handling.
5. Keep pending cancels reserved until exchange acknowledgement; reconcile late fills.
6. Define order ID/execution ID scope and deduplicate across reconnects.
7. Verify lifecycle, amendments/priority, self-trade prevention, expiry and rate limits.
8. Replay official sample messages and compare golden ledger/book transitions.
9. Run sandbox disconnect/duplicate/out-of-order and delayed-execution tests.
10. Re-run all invariants and measure tournament latency independently of simulation latency.

External dependencies: official specification, evaluation data, access permissions, coordinator-confirmed calendar cutoff, tournament asset constraints and recovery semantics. No credentials are currently required by this project. Never fabricate these details to make a compatibility claim.
