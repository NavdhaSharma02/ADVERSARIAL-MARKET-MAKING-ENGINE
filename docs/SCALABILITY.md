# Scalability and observed limits

The scenario suite measures2,000 versus20,000 configured steps across three independent seeds. Results and heap/latency/allocation fields are in BENCHMARKS/results. This is10× run length, not10× arrival rate, live book size or parallel clients. MIXED regime blocks become longer, so financial trajectories differ; no linear capacity or causal scaling exponent is claimed from six runs.

The filled100,000-step stress is a more useful memory test than the initial extreme-latency run with zero fills. It processes over a million submissions and retains historical order IDs plus owned execution identities. Source establishes O(total orders+executions) identity memory even with bounded live depth/history. After-run heap/GC are measured, but not retained-size/peak-capacity proofs. The run completes in512MiB; indefinite uptime needs a different retention contract.

Observed work to investigate: OrderBook.expire scans live orders; orders() sorts for snapshots/reconciliation; depth/snapshots allocate records/lists; fee/pro-rata uses BigInteger intermediates. jfr-analysis.json records sampled allocation weights and hot frames, while ThreadMXBean measures simulation-thread allocated bytes. A sampled frame alone is not a causal bottleneck. No unmeasured speedup is asserted.

Remediation order: reduce repeated observation copies/serialization (already applied to API history); profile primitive structures/pooling with oracle parity; index expiry only when live-order scale justifies it; define session-scoped namespaces and durable/checkpointed deduplication before evicting tombstones; parallelize independent runs/assets only after defining cross-asset risk. Keep the financial owner per causal chain. Simply deleting historical IDs would weaken duplicate protection.

Dashboard publishes latest state at most4Hz to at most16 consumers. History is sampled/capped and consumers skip intermediate states; no growing stream event queue exists. Serialization still contends for host CPU. The trusted-local command executor does not provide verified hostile-flood bounds, and no streaming saturation benchmark was performed. Production requires bounded command admission, per-client budgets, auth/TLS, durable recovery and measured load testing. No distributed infrastructure is justified for the verified local workload.

Revisit optimizations with an isolated target workload, warm-up/repetitions, saved environment and paired invariant/oracle checks. Report throughput, tails, allocation, GC and regressions rather than a fastest sample.

## Phase II foundation

Tenfold run length and tenfold arrival intensity are separate experiments. Phase II existing-policy benchmark repeats the former. Independent intensity scaling remains pending.
