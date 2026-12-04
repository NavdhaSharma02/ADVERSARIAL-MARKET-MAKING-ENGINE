# Scalability and observed limits

> Phase II continuation: see [continuation guide](PHASE2_CONTINUATION.md), [task tracker](PHASE2_TASK_TRACKER.md) and [verification](PHASE2_VERIFICATION.md) for newer implementation and evidence. Earlier measurements below retain their original scope.

The scenario suite measures2,000 versus20,000 configured steps across three independent seeds. Results and heap/latency/allocation fields are in BENCHMARKS/results. This is10× run length, not10× arrival rate, live book size or parallel clients. MIXED regime blocks become longer, so financial trajectories differ; no linear capacity or causal scaling exponent is claimed from six runs.

The filled100,000-step stress is a more useful memory test than the initial extreme-latency run with zero fills. It processes over a million submissions and retains historical order IDs plus owned execution identities. Source establishes O(total orders+executions) identity memory even with bounded live depth/history. After-run heap/GC are measured, but not retained-size/peak-capacity proofs. The run completes in512MiB; indefinite uptime needs a different retention contract.

Observed work to investigate: OrderBook.expire scans live orders; orders() sorts for snapshots/reconciliation; depth/snapshots allocate records/lists; fee/pro-rata uses BigInteger intermediates. jfr-analysis.json records sampled allocation weights and hot frames, while ThreadMXBean measures simulation-thread allocated bytes. A sampled frame alone is not a causal bottleneck. No unmeasured speedup is asserted.

Remediation order: reduce repeated observation copies/serialization (already applied to API history); profile primitive structures/pooling with oracle parity; index expiry only when live-order scale justifies it; define session-scoped namespaces and durable/checkpointed deduplication before evicting tombstones; parallelize independent runs/assets only after defining cross-asset risk. Keep the financial owner per causal chain. Simply deleting historical IDs would weaken duplicate protection.

Dashboard publishes latest state at most4Hz to at most16 consumers. History is sampled/capped and consumers skip intermediate states; no growing stream event queue exists. Serialization still contends for host CPU. The trusted-local command executor does not provide verified hostile-flood bounds, and no streaming saturation benchmark was performed. Production requires bounded command admission, per-client budgets, auth/TLS, durable recovery and measured load testing. No distributed infrastructure is justified for the verified local workload.

Revisit optimizations with an isolated target workload, warm-up/repetitions, saved environment and paired invariant/oracle checks. Report throughput, tails, allocation, GC and regressions rather than a fastest sample.

## Phase II foundation

Tenfold run length and tenfold arrival intensity are separate experiments. Phase II existing-policy benchmark repeats the former. Independent intensity scaling remains pending.

## Arrival intensity

The Phase II matrix varies arrivals per step while keeping 2,000 steps fixed. Actual median submissions rise from 23,653 to 49,530 for refresh liquidity and 17,143 to 45,741 for persistent liquidity between 1× and 10×. The raw manifest contains all five seeds per cell and per-step latency samples. Historical identity retention remains a memory-growth limitation. The 20,000-step run and earlier foundation duration measurements address a separate workload dimension.

## Updated 100,000-step run

At source checkpoint `473b8f1`, a 100,000-step refresh-model run completed with the circuit breaker latched and 2,762 owned fills. It retained 1,165,234 order IDs and 2,762 execution IDs, with zero pending economic labels after termination and 100 bounded audit events. The process peak RSS was 483,416 KiB with a 512 MiB Java heap cap. Docker image construction overlapped this run, so its runtime is not an isolated throughput measurement. The circuit breaker reduced later trading activity. Raw configuration and outcomes are in `results/phase2/completion/duration-100k`. Retained identity growth remains a deliberate duplicate-protection trade-off.

A separate diagnostic kept each simulator reachable, requested a full GC and observed used Java heap of 5,160,256 bytes at 2,000 steps, 30,955,408 bytes at 20,000 steps and 112,764,232 bytes at 100,000 steps. These are whole-heap observations after a requested GC, not exact retained-size accounting. The 100,000-step run entered the circuit breaker. The reproducible probe and raw output are `benchmarks/RetainedHeapProbe.java` and `results/phase2/completion/retained-heap.jsonl`.
