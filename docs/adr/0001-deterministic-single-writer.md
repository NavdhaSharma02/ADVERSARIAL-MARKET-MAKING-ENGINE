# ADR 0001 — Deterministic single writer and independent runs

Status: accepted for local simulator. Date: 2026-12-04.

Context: correctness has the highest assessment weight. Concurrent mutation of the book, reservations and ledger would require transactional ordering and complicate replay.

Alternatives: lock each component; actor-per-component; Disruptor; single ordered loop. Select one owner for each simulation, with an ordered event sequence. Independent simulations can run in parallel, but no shared mutable financial state is allowed. The API receives immutable snapshots; a separate bounded streaming path handles I/O. This is an architectural constraint, not formal proof of all invariants.

Disadvantages: a run uses one CPU for financial transitions. Snapshot allocation has overhead. A single large run cannot scale across cores automatically. Performance must be measured before introducing specialized queues.

Revisit when profiling demonstrates that event dispatch, rather than strategy/validation/snapshot allocation, dominates a documented workload, and an alternative preserves deterministic ordering in tests.
