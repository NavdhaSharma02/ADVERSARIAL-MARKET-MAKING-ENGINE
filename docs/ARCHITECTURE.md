# Architecture

Current user-facing product name: **Orchid — Market Making & Risk Intelligence**. The historical codebase name AMME remains in Java package names and benchmark artifacts. Orchid is an independent simulation project for Yubi Problem 3, not an endorsed product.

> Phase II continuation: see [continuation guide](PHASE2_CONTINUATION.md), [task tracker](PHASE2_TASK_TRACKER.md) and [verification](PHASE2_VERIFICATION.md) for newer implementation and evidence. Earlier measurements below retain their original scope.

AMME is a funded, long-only, single-asset **synthetic** market-making laboratory. It separates a framework-independent Java21 state machine from an optional Spring MVC service and Next/React terminal. The unit of price/cash is a cent; the unit of quantity is a whole asset unit; the unit of simulated time is a step. One step has no asserted real-time duration. Starting equity is1,500,000 cents:1,000,000 cash and50 units marked/costed at10,000.

```mermaid
flowchart TD
  RNG[Seeded exogenous price / liquidity / flow streams] --> EX[MatchingEngine / FIFO OrderBook]
  EX --> PUB[PublicMarket observations]
  PUB --> EST[EWMA volatility / weighted touch / ToxicityMonitor]
  EST --> Q[Five strategy implementations]
  Q --> LAT[Pending replacement intentions / discrete latency]
  LAT --> R[Independent RiskManager reservations]
  R --> EX
  EX --> F[FillProcessor deduplication]
  F --> L[Average-cost Ledger]
  L --> R
  EX --> V[Per-step book / ledger / reservation invariants]
  V --> SNAP[Immutable snapshots and bounded audit]
  SNAP --> CLI[Headless evaluation / benchmark / replay]
  SNAP --> API[Single-owner SimulationService]
  API --> STREAM[Latest-state bounded SSE I/O]
  STREAM --> UI[Next.js seven-view terminal]
```

## Ownership and interfaces
`ExchangeAdapter` declares submit/cancel/amend/expire/depth/orders/best/verify. `MatchingEngine` adapts the local `OrderBook`. `MarketMakingStrategy.quote(PublicMarket, inventory, remaining)` cannot access an exchange object, private fair value, opponent identity or RNG. It produces a `Quote` intention, not an authorized order. `RiskManager.reserve` must approve each arrival before the simulator calls the exchange. `FillProcessor` validates owned executions against accepted reservations, applies ledger entries once and releases executed quantity.

The simulator owns these objects and serializes transitions. Financial state is not shared with REST handlers. `SimulationService` commands are queued to one scheduled owner; an AtomicReference publishes immutable DTOs. SSE handlers use separate bounded virtual I/O threads and skip intermediate publications. UI wall-clock pacing is distinct from virtual latency. Independent runs share no mutable state.

## Event ordering
At step t: expire orders; evolve latent price; replace finite external depth; observe public touch; check risk; deliver due replacements; decide on public information every five steps; deliver zero-latency decisions; process opposing orders; observe final public book; update once-per-step estimators and matured markouts; update circuit breaker; cancel on halt/end; verify; publish. Events at equal virtual time follow this fixed code order and monotonically allocated IDs. An informed opponent may see latent current fair value; our strategy never receives it. No actor sees the next random draw.

Cancellation arrives with the replacement intention. Existing accepted orders remain fillable and reserved in transit. A pending intention is not an exchange-accepted order. Post-only and fresh capital checks happen at arrival, so intentions can be rejected. Final cancellation releases our reservations; inventory is marked, not magically liquidated.

## Explicit simplifications
External liquidity is finite at any instant, but replenishes each step and has no modeled capital ledger. Its refreshed orders lose priority. Competing maker quotes have synthetic zero placement latency; our latency is configurable. These policies affect economics and are not a calibrated exchange. There is no hidden queue, auction, cross-asset hedge, borrowing, shorting, production authentication, durable recovery or verified tournament protocol. Memory includes historical ID/execution deduplication records and therefore grows with activity even though UI/audit histories are bounded. See SCALABILITY.md.

The architecture is modular by Java packages rather than JPMS modules: Spring reflection and a single deployable do not justify a module-path migration. No Kafka/database/Disruptor is introduced without workload evidence. ADR0001–0003 explain alternatives and revisit conditions.

## Phase II foundation

The Phase II submit wrapper captures a public book reference before matching. MarketObservation refreshes touch, depth and midpoint together. Two isolated attribution trackers reconcile settled inventories without feeding exogenous values to a strategy.

## Phase II continuation

`Simulator` owns event sequencing, reference capture, exchange interactions and the independent risk gate. `PublicMarket` supplies strategies with public observations and eligible estimator predictions. `QuoteIntent` represents independent sides. The economic markout tracker maintains exact-horizon eligibility, while the attribution tracker independently reconciles both valuation channels. `MarketModelOptions` selects the historical refresh model or persistent liquidity. The REST layer publishes immutable live diagnostics and a compact saved-experiment document. See `PHASE2_CONTINUATION.md` for the data flow and numerical example.
