# Invariants and empirical verification

> Phase II continuation: see [continuation guide](PHASE2_CONTINUATION.md), [task tracker](PHASE2_TASK_TRACKER.md) and [verification](PHASE2_VERIFICATION.md) for newer implementation and evidence. Earlier measurements below retain their original scope.

No formal proof/model checking is claimed. A single-writer/independent-gate boundary is guaranteed by the intended ownership architecture; correctness of each implementation is exercised empirically by assertions and tests. Arbitrary concurrent mutation of a core object is unsupported. Money is long cents; lots whole units. Every simulator step and finalization calls book/ledger/risk verification.

| # / Definition and why | Enforcement / source | Automated evidence | Counterexamples, assumptions and limits |
|---|---|---|---|
|1 No overfill: executed quantity cannot exceed admitted quantity | OrderBook matching subtracts min(incoming,maker); FillProcessor checks remaining reservation | OrderBookTest; FIFO and stateful properties; FillProcessorTest | Multiple partial fills, fill-before-STP; remote exchange reports need adapter reconciliation |
|2 Canceled/expired remainder cannot execute | Removal from level+ID maps; expiry before matching | OrderBookTest cancellation/expiry; random oracle sequences | Orders remain live while cancellation intention is in flight; no retroactive cancellation |
|3 Each execution unique | Monotonic matching ID; coordinator content map | FillProcessorTest; stateful execution-ID set | ID scope is one exchange session/run; indefinite lifetime counters are not modeled |
|4 Duplicate reports do not double count | Ledger/FillProcessor ID-to-content dedup; conflict rejects | LedgerTest; FillProcessorTest;300 property cases | Tombstones consume memory; no unsafe eviction |
|5 Invalid price/quantity cannot enter book | Order constructor bounds/checked notional; preflight before mutation | OrderBookTest and random invalid operations | Market order price0 is an explicit type convention; malformed objects fail before settlement |
|6 Prices respect tick | Configurable OrderBook(tick,lot) admission and amendment preflight | configurableTickLotRejectBeforeMutation | Simulator default tick1 cent; arbitrary UI tick configuration is not exposed |
|7 Quantity respects lot | Same book preflight, including markets | Tick/lot test | Whole-unit ledger; no fractional instruments |
|8 Price-time priority | Ordered price maps and insertion-ordered queues, maker-price execution | Hand-worked FIFO;250 size cases;100 linear-oracle sequences | Amend always loses priority; no hidden/iceberg/auction modes |
|9 Ledger identity exact | Ledger.verify: E−E0=realized+unrealized−fees | LedgerTest;300 generated cases;every step; scenario evidence script | Average cost excludes fees; marked equity is not liquidation cash |
|10 Quantity exposure bounded | Risk.reserve checks current+all buys<=200; sell units funded | RiskManagerTest; stressed simulations; concurrent API snapshots | Price jumps can breach a currency valuation cap without changing units; notional is admission protection |
|11 Outstanding orders included | Reserved cash, units and buy quantities; gross notional cap | RiskManagerTest notional/reservation cases | Opposite-side orders are not netted; no assumption both sides fill |
|12 No negative cash without borrowing | Split-fee cash reservation plus atomic checked ledger | LedgerTest, RiskManagerTest, property/system checks | Passive maker settlement assumption; generic remote/aggressive settlement needs extra preflight |
|13 No unauthorized shorting | Sells reserve units; ledger rejects sell>inventory | Ledger/risk tests; all scenarios | Shorting/leverage deliberately disabled |
|14 Deterministic financial state | Split seeded exogenous RNG, fixed stage order, stable enum mixture map | SimulatorTest;four independent JVMs;profile/unprofile summary parity | Same supported JDK/input/config/options; wall time, GC/timestamps intentionally vary |
|15 Legal lifecycle only | Submit/open/fill/cancel/expire/STP transitions; cancel/replace fresh ID; finished step no-op | OrderBookTest; SimulatorTest; stateful property | Terminal states appear in reports/audit and used-ID tombstones, not a production durable order-state service |
|16 Invalid input preserves valid state | Validate constructor/tick/lot/aggregate/amend/clock before mutation; compute ledger next state before assignment | Overflow/backward-clock/amend regressions; API malformed/fractional/unknown inputs | Rejected requests may produce an audit/rejection status; no financial mutation permitted |
|17 Circuit stops prohibited new exposure | Latched RiskManager.halted; Simulator clears pending/cancels | RiskManagerTest circuit cases; stress | Cannot undo losses or liquidate residual inventory at a guaranteed price |
|18 No future/private strategy inputs | PublicMarket contains public observations+venue constraints only; markouts and labels stay offline | Interface inspection;public-estimator tests;deterministic traces | Not formal noninterference proof; dashboard diagnostics are not strategy inputs |
|19 Strategy cannot bypass risk | Quote intention→arrival post-only→RiskManager→exchange; no exchange reference in strategy API | Integration/property tests; architecture trace | The application owner must preserve the boundary when adding a new adapter |
|20 Concurrency cannot duplicate settlement | One owner per financial run, immutable publications; execution dedup | Concurrent API reader/control test; duplicate-fill tests | Core is not safe for arbitrary simultaneous calls; HTTP flood/remote recovery not verified |

## Additional regressions
Aggregate depth rejects a second same-level quantity that would overflow long and leaves old depth readable. Extreme passive sell proceeds reject before exchange submission. Volatility advances once per completed virtual step rather than once per book read. Undefined ratios return null. Emergency stop cancels accepted owned orders and releases all reservations without inventing liquidation fills. Their exact tests are in TESTING.md.

## Evidence limits
Final actual counts/commands are in results/verification.json. The initial worker26-method/590-case report was superseded by independent review and additional regressions; it is not the final aggregate. The maximum-duration filled stress in results/stress.json processes100,000 steps and over a million exchange submissions with invariants enabled; an earlier extreme-latency run had no fills and is not cited as filled-load capacity. Bounded history does not establish bounded total memory. Simulator counterparty funding and regular LP replenishment are stylized; no assertion here proves realistic exchange economics or real-market profitability.

## Phase II foundation

Both Phase II attribution channels must reconcile with each other’s source ledger balances and their own reference-path identities. Invalid amendments are rejected before the original can be canceled. An exogenous mark is reserved for research valuations.

## Phase II reference and queue conditions

A fill's economic label is eligible only with valid pre-match and exact-horizon references. A terminal or invalid observation is censored. Delayed intentions are checked against the current public reference, touch, age and risk gate. A retained quote cannot receive additional quantity at its old queue position. Complete exogenous path fingerprints are compared within paired experiment cells. `ArrivalAndReferenceTest`, `EconomicMarkoutTrackerTest` and `PhaseTwoMarketTest` exercise these conditions. These are automated checks under the local simulator assumptions, not a formal proof.
