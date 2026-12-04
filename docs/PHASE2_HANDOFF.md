# Phase II handoff

> This section records the foundation checkpoint. For the continuation and validation decision, see [Phase II continuation](PHASE2_CONTINUATION.md) and [verification](PHASE2_VERIFICATION.md).

AMME studies synthetic market-making under a deterministic FIFO exchange and independent funded risk gate. Phase I reviewed revision is `8f7d346fd915c533cc655433154b357b43a99009`. The verified Phase II Java source checkpoint is `6337feb4e57677853a61f947ae1726d632028ca4`.

Begin with PHASE2_TASK_TRACKER and PHASE2_DEFECT_REGISTER. Inspect Simulator.submit/measureBook, ReferencePrice, PnlAttributionTracker and OrderBook.amend, then review the unit/property tests and attribution-summary.json. Both attribution channels reconcile across all 285 existing-policy benchmark rows. The exogenous reference is offline and paired across strategies. Historical adaptive gains are concentrated in TRENDING, and the heuristic informed-label classifier still reports zero true positives. The existing strategy formulas are retained.

The competitive sequence is incomplete. Resume at II-05, then implement the approved outcome tracking, market policy, refresh policy and candidates in order. No candidate was trained, frozen, evaluated on the reserved final split or promoted. The next reviewer should check the precise semantics of markout censoring and quote-outcome sampling before selection work. Yubi's official protocol remains unavailable.

The review packages preserve tested source, actual outputs, historical evidence, the provided specifications, Git metadata and this handoff. See PHASE2_REMAINING_WORK for boundaries and missing acceptance fixtures.

## Continuation handoff

Simulation source checkpoint `4ad092446c52366d32926389a7c2441a603e77c5` produced the corrected experiments. Later source and documentation checkpoint `1826467` includes the dashboard parameter controls and compact publication. The validation decision retains control because both candidates failed the public execution-contribution floor. Final seeds remain unused. See `PHASE2_EXPERIMENT_RESULTS.md`, `PHASE2_VERIFICATION.md`, `FINAL_AUDIT.md` and the raw continuation artifacts. The external tournament API remains unavailable. The final archive manifest records included artifacts and any remaining gaps.
