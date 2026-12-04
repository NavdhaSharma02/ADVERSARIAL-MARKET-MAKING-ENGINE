# Interview preparation

> Phase II continuation: see [continuation guide](PHASE2_CONTINUATION.md), [task tracker](PHASE2_TASK_TRACKER.md) and [verification](PHASE2_VERIFICATION.md) for newer implementation and evidence. Earlier measurements below retain their original scope.

These answers describe AI-assisted code and executed evidence; they do not assert that you have personally reviewed it. Read the linked guides, calculate the examples yourself and run the modification exercises before claiming mastery. Evidence numbers are in BENCHMARKS.md/results rather than memorized marketing claims.

## Beginner: finance and the first state transition

| Question | Defensible answer and code to inspect | Follow-up |
|---|---|---|
| What is market making? | Simultaneously offering to buy and sell, supplying immediacy while bearing inventory/information risk. `MarketMakingStrategy` produces a two-sided Quote. | Why can both quotes be profitable-looking yet lose? |
| What is a limit order book? | Queues of funded trading intentions ordered first by price, then arrival. OrderBook uses ordered price maps and FIFO level maps. | Trace a partially filled order. |
| What is the spread? | Best ask minus best bid; our quoted spread can differ from the market spread. `Snapshot` has both touch and our prices. | Why is spread not net profit? |
| Why can a maker earn money? | A completed buy-low/sell-high cycle can capture spread after fees. No guarantee of both fills or favorable mark. | Include two per-fill rounded fees. |
| Why can a maker lose? | Price moves, one-sided inventory, costs and stale fills can dominate spread. `markouts`, equity and fees expose this. | Explain a buy9998 marked9990. |
| What is adverse selection? | A counterparty trades because our price is stale or favorable to its information. Informed opponent sees current latent fair; we do not. | Is every aggressive trader informed? |
| What is toxic flow? | Flow correlated with unfavorable future maker prices; it is an economic risk, not necessarily malicious intent. ToxicityMonitor is a heuristic. | Why not label every jump malicious? |
| What is inventory risk? | Held units gain/lose with the market; pending buys can increase inventory further. RiskManager includes all buys in worst-case exposure. | Why not net buys against resting sells? |
| What is mark-to-market P&L? | Equity minus starting equity at a declared observed midpoint. Ledger separates realized/unrealized and fees. | Is this executable liquidation value? No. |
| What is AS? | A diffusion/arrival-intensity model balancing spread revenue with inventory utility. Strategies uses a bounded effective-horizon approximation. | Derive units of gamma sigma² tau. |
| How is ADAPTIVE different from FIXED? | It combines inventory skew, public weighted touch, volatility, flow/depth defense and cost/latency buffers. | Which components actually helped in ablations? Read raw rows. |

## Intermediate: Java and architecture

| Question | Answer tied to implementation | Follow-up |
|---|---|---|
| Why Java? | Strong numeric types, mature tooling, JIT and measurement ecosystem; pure JDK financial core. This project measures its implementation, not Java superiority. | Compare allocation-heavy Java with a primitive design. |
| Why Java21? | LTS target, records and virtual I/O threads; the event loop itself uses no virtual-thread concurrency. | Where is a record still mutable through a list? Defensive copies matter. |
| Why TreeMap/LinkedHashMap/HashMap? | Ordered price discovery, FIFO per level, known-ID cancellation. Explain O(log P) level work and expected O(1) ID operations. | What about an intrusive queue or tick array? |
| How does the event loop work? | Simulator.step serializes expiry, public updates, due intentions, quoting, actual matching, accounting and verification. | What happens at equal timestamps? Fixed stage order. |
| Where is concurrency used? | API owner vs independent HTTP/stream I/O, plus potentially independent runs. Financial mutation has one writer per run. | Draw the AtomicReference publication boundary. |
| Why not parallel matching? | Price-time priority, risk and ledger form a causal chain; locks/coordination can cost more than useful parallel work. | What could be parallelized safely? Independent assets/runs after defining cross-risk. |
| How avoid races? | No external mutation references; immutable snapshots and owner-serialized commands. Core instances are deliberately not thread-safe for arbitrary callers. | Is an unmodifiable map enough for mutable nested objects? |
| How does JVM affect latency? | Warm-up, compilation, allocations, GC and scheduling affect tails. JMH forks/warmups and JFR distinguish these. | Why not benchmark the first100 steps once? |
| How is GC handled? | Bounded UI history, modest live book and fixed512MiB measurement heap; tombstones grow with activity. No zero-GC claim. | How would you measure bytes/step? ThreadMXBean/JFR. |
| Why reject Disruptor initially? | It solves a specific queue/coordination workload, not automatically matching/accounting costs. No measured queue bottleneck justifies it here. | What experiment would justify adoption? |
| How is core framework-independent? | No Spring/JSON/network references inside domain/book/ledger/risk/strategy/simulation. CLI creates Simulator directly. | Can you compile core alone with javac? |
| Why no database/Kafka? | Seeded local runs and bounded observations do not require distributed durable infrastructure. | What must change for crash recovery? |
| How does UI avoid blocking core? | Separate streaming threads read atomic immutable publications; bounded clients skip states. Downsampled histories reduce repeated serialization. | Can CPU contention still affect measured performance? Yes. |
| Why did SSE fail initially? | Next gzip buffered tiny repeated idle publications. Reproduced10-byte gzip header vs2232 direct bytes/2s; compress:false plus regression fixes it. | How would reverse-proxy buffering reintroduce it? |

## Advanced: mathematics, state and failures

| Question | Answer and evidence | Follow-up |
|---|---|---|
| Why this architecture? | It makes the authorization/settlement chain and public-information boundary explicit, prioritizing invariants over fashionable infrastructure. ARCHITECTURE/ADRs explain alternatives. | Replace the simulator without bypassing risk. |
| Why these equations? | AS supplies an interpretable reservation/spread reference; weighted touch and flow heuristics address observed queue information outside the paper. STRATEGY_DESIGN states deviations. | What optimality claim is valid? None for the adapted heuristic. |
| Why these parameters? | Validated defaults are frozen; calibration searches a small declared gamma/k grid on11–13 and reports21–23, separate from101–105. | Why is this not structural intensity estimation? |
| How is volatility calculated? | Once-per-step EWMA of observed midpoint differences, alpha.06, sigma=sqrt(variance), with initialized variance1. | Why did twice-per-step updates distort units? |
| How is toxicity detected? | Public signed volume persistence, price agreement, depth depletion and arrival anomaly. Score is bounded, not a probability. | What does false-positive mean under our narrow label? |
| How maintain precision? | Checked long cents/whole units, BigInteger fee/pro-rata intermediates, outward quote rounding and configurable tick/lot book admission. | How does a partial sell preserve residual basis? |
| What happens as inventory grows? | Center shifts downward; adaptive sizing reduces; reservations prohibit quantity over200 or unfunded sales. | Does canceling a buy immediately release cash in transit? No. |
| What if market crashes? | Inventory mark falls, quotes adapt, breaker latches at15% drawdown and cancels; no guarantee of limiting already-incurred/slippage losses. | Why can final inventory still be risky? |
| What if fills arrive late? | Local latency keeps accepted orders active until replacement arrives; unique execution IDs prevent duplicate settlement. A remote asynchronous adapter needs pending-ack/recovery work. | Design that state machine live. |
| What if data is stale? | Risk rejects observations older than50 steps and rechecks at arrival; stale crossing quotes also fail post-only. | Can we infer real-time freshness from arbitrary virtual steps? No. |
| What is our cost-basis method? | Aggregate average cost with proportional floor allocation and exact residual on final close; fees separate. | Reconcile buy2@100, sell1@105 with fees. |
| Why not doubles in ledger? | Rounding drift breaks exact conservation and equality under replay. Estimators tolerate approximations; settlement does not. | Where can long overflow before division? |
| Can API stop leave accepted orders? | Simulator.stop cancels owned orders, clears intentions, verifies and publishes STOPPED. It does not liquidate holdings. | How is reset different? |

## Verification and adversarial defense

| Question | Answer | Follow-up |
|---|---|---|
| How guarantee no duplicate accounting? | Ledger and coordinator retain ID-to-content maps; identical re-delivery is a no-op, conflicting content fails. | How long must IDs be retained after reconnect? |
| How enforce positions? | Reserve current inventory+all possible buy fills, cash with split fees and sell units independently. Verify against book after each step. | Why is position notional only an admission bound under price jumps? |
| How test adverse behavior? | Individual opponent mixtures, mixed regimes, fee/latency shocks, component ablations and random sequences. | Are synthetic labels real-market ground truth? No. |
| What do property tests add? | Generated sequences find interactions beyond hand-selected examples; a separate linear FIFO oracle checks cancels/expiry/partial/duplicate paths. | What is shrinking, and how reproduce a seed? |
| How ensure determinism? | Split seeded exogenous RNGs, stable event order and enum-ordered mixture serialization; four independent JVM summary comparisons. | Are timings/timestamps deterministic? No, excluded. |
| How prevent look-ahead? | PublicMarket has no latent/future/identity fields; markouts mature offline; strategy receives only public observations and own position. | Can a DTO accidentally leak future diagnostics? Keep it outside strategy. |
| How fair is the simulator? | Same actual finite FIFO matching and risk across strategies; common exogenous seeds. LP refresh/competitor latency remain stylized asymmetries. | Design refresh/latency sensitivity experiments. |
| Are invariants formally proved? | No. Architecture enforces single-writer/gate boundaries; assertions/property/system tests supply empirical evidence under stated assumptions. | What would model checking cover that tests do not? |
| What genuine bugs did review find? | Extreme sell/depth overflow, repeated volatility decay, nondeterministic mixture summary, undefined Sharpe, UI fee/drawdown formatting and SSE buffering. Audit log names fixes/tests. | Recreate one minimal counterexample. |

## Performance, scalability and AI ownership

| Question | Answer | Follow-up |
|---|---|---|
| Actual throughput/latencies? | Quote the current BENCHMARKS table and exact raw result/command, distinguishing steps, submissions and JMH operations. | Why is p99.9 null in2,000-step runs? Too few samples. |
| Why trust benchmarks? | Warm-up, repeated seeds/forks, exact environment, pinned build, raw JSON and unfavorable cases; shared-host noise and synthetic assumptions remain. | What changes under a pinned isolated CPU? |
| What is the bottleneck? | Source has order scans/sorts, snapshot copies, allocation and retained identities. Use JFR samples/allocations before a causal optimization claim. | Design an A/B benchmark with oracle parity. |
| What happens at10×? | Measured2k→20k run-length workload, three seeds each; retained IDs grow with submissions and GC changes observed heap. This is not10× arrival-rate proof. | How to model10× simultaneous live orders separately? |
| What changes in production? | Official protocol, durable journal/recovery, authentication, asynchronous risk reservations, exchange limits, clock synchronization, monitoring and calibrated data. | Which change threatens deterministic replay most? |
| Which parts were AI-assisted? | Requirements, research, code, tests, docs and review; gpt-6.1-sol via Codex/T3. No claim that you personally authored/reviewed every line. | Show the actual audit and explain one correction unaided. |
| What have I personally verified? | You must answer from your own actions. This repository records AI-executed verification; complete the learning exercises and keep a personal checklist. | Demonstrate a live numerical trace without AI. |

## Live modification exercises

Beginner: change fixed spread through StrategyParameters, predict resulting quotes, run StrategiesTest. Intermediate: add a configurable tick5/lot10 exchange and show invalid amendments preserve old priority. Advanced: add a fill-weighted markout alongside quantity weighting, handle end censoring and derive expected values independently. Adversarial: make a cancellation race with an execution, design asynchronous accepted/pending/cancel-requested states and prove reservations remain safe through duplicate/out-of-order reports. Performance: replace an orders() scan only after profiling, retain oracle parity and report allocation/tail changes including regressions.

## Phase II defense questions

**Why distinguish carried marks from learning labels?** A carried mark permits a consistent financial valuation when a book is one-sided. It is not a fresh observation at the designated horizon, so using it as an empirical outcome would introduce stale labels. See `EconomicMarkoutTracker`.

**Why can a candidate show better total P&L and still fail promotion?** In the synthetic validation matrix, both candidates improved mean paired exogenous P&L, but public-reference net execution contribution was below the predeclared floor. Inventory exposure and valuation channel therefore matter. See `results/phase2/continuation/validation/selection-decision.json`.

**Why retain a quote?** An unchanged surviving order keeps its time priority. New quantity cannot inherit that priority. The trade-off is an older quote that can become stale, so age, validity, passivity and risk checks still apply.

**What can be claimed about the final split?** It remains unused because validation did not authorize a freeze. The 30 validation seeds are not held-out final evidence.

**How are competitor cancellation delays modeled?** The simulator captures the competitor order IDs present when the cancellation intention is created and applies cancellation to those IDs when its configured delay expires. A later replacement is not accidentally canceled by the earlier intention. Omitted delay fields preserve the historical market-model behavior. `PhaseTwoMarketTest` verifies distinct placement and cancellation timing.

**What does a quote-omission reason prove?** `QuoteDecision` reports the candidate rule that actually prevented a side from being emitted, such as unavailable sell inventory or an excessive required spread. It describes a strategy decision; the independent risk gate may still reject a proposed order later.

**How is the final split protected?** `ExperimentCli` checks the seed range, frozen plan hash, source revision and every validation gate. It atomically claims the final evaluation once. A failure after the claim remains consumed for review because final outcomes may have been exposed. This is a local workflow control, not protection from a user who can alter the filesystem.

**What did the snapshot probe establish?** On five shared-host seeds, full-history and metrics-only runs matched inventory, P&L, fees, fills, both attribution channels and the exogenous-path fingerprint. It measured wall time and current-thread allocation for both modes. The small fixed-order experiment is not a controlled production speedup claim.

**What would you implement live?** Add a new quote-omission rule, write a numerical candidate test that demonstrates the exact reason and unchanged opposite side, then trace the value through `QuoteDecision`, the simulation diagnostic and `PhaseTwoPanels`. Explain why risk admission remains independent.

## Phase III final decision questions

**Why promote a strategy when it lost money?** `PROMOTE` means it passed the frozen relative gates versus this simulator's control, not that it is profitable. ADAPTIVE_V2 lost a mean 4,870.72 cents per run under exogenous valuation; its 95% interval was entirely negative. It improved paired mean versus control by 9,147.19 cents. I would describe the result as relative risk/return improvement in a synthetic model.

**Why do public and exogenous execution contributions differ?** Public reference is observable to the agent and may be stale/carry-forward; exogenous reference is a synthetic research price available only to offline evaluators. They answer different valuation questions. Neither is automatically real fair value. The final V2 contributions were +2.5158 cents/unit public and −1.8453 cents/unit exogenous.

**Why does a positive total P&L not prove good execution?** Inventory carry, directional exposure, fees and execution edge are distinct components. A strategy can earn from price drift while losing versus a funded-hold baseline or paying toxic flow. This is why paired P&L, per-filled-unit execution, inventory and downside are reported separately.

**Why retain the old Phase II gate if it had a limitation?** The gate was predeclared for Phase II; changing it after observing data would invalidate that decision. Phase III used a newly frozen prospective protocol and fresh validation to split profitability, per-unit execution, participation and risk.

**Why not evict old execution IDs with a TTL?** An arbitrarily late duplicate could then be counted twice. Exact deduplication identity is retained unless a protocol provides a bounded idempotency window or durable compaction proof.

**Does the risk gate enforce a continuous marked-notional ceiling?** It checks funded cash/inventory reservations and configured checks at admission. Price can move after admission; that is not a continuously maintained market-value ceiling.

**What does trend concentration mean?** Over 70% of positive paired advantage came from TRENDING. Therefore I avoid claiming broad market generalization, even though directions were balanced and both model families were tested.

See `results/phase3/final/decision.json`, `docs/PHASE3_VERIFICATION.md` and `docs/PHASE3_EVIDENCE_INDEX.md` for exact definitions and values. The final experiment was run once; do not tune on its seed range.
