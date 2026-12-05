# Phase II handoff

> This section records the foundation checkpoint. For the continuation and validation decision, see [Phase II continuation](PHASE2_CONTINUATION.md) and [verification](PHASE2_VERIFICATION.md).

AMME studies synthetic market-making under a deterministic FIFO exchange and independent funded risk gate. Phase I reviewed revision is `8f7d346fd915c533cc655433154b357b43a99009`. The verified Phase II Java source checkpoint is `6337feb4e57677853a61f947ae1726d632028ca4`.

Begin with PHASE2_TASK_TRACKER and PHASE2_DEFECT_REGISTER. Inspect Simulator.submit/measureBook, ReferencePrice, PnlAttributionTracker and OrderBook.amend, then review the unit/property tests and attribution-summary.json. Both attribution channels reconcile across all 285 existing-policy benchmark rows. The exogenous reference is offline and paired across strategies. Historical adaptive gains are concentrated in TRENDING, and the heuristic informed-label classifier still reports zero true positives. The existing strategy formulas are retained.

At the foundation checkpoint the competitive sequence was incomplete. The later Phase II continuation implemented and evaluated the candidates, and retained control after validation. Its Phase II final split was withheld and not accessed under the Phase II decision. The owner later authorized a distinct Phase III protocol, which used that numeric range once; see `PHASE3_HANDOFF.md`. Yubi's official protocol remains unavailable.

The review packages preserve tested source, actual outputs, historical evidence, the provided specifications, Git metadata and this handoff. See PHASE2_REMAINING_WORK for boundaries and missing acceptance fixtures.

## Continuation handoff

Simulation source checkpoint `4ad092446c52366d32926389a7c2441a603e77c5` produced the corrected experiments. Later source and documentation checkpoint `1826467` includes the dashboard parameter controls and compact publication. The validation decision retains control because both candidates failed the public execution-contribution floor. Final seeds remain unused. See `PHASE2_EXPERIMENT_RESULTS.md`, `PHASE2_VERIFICATION.md`, `FINAL_AUDIT.md` and the raw continuation artifacts. The external tournament API remains unavailable. The final archive manifest records included artifacts and any remaining gaps.

## Final completion handoff

At this Phase II checkpoint, source `4860e3e2998ae2b8137c8277e4327508a44b342e` added p99.9 reporting for sufficiently large systems samples and the financial simulation source was replayed at `a2289ec0d4e0f731fcb22ace8eee972428d9ab8f`. The Phase II candidates failed their predeclared validation gate; the Phase II final range was unused at that time. A later, separately authorized Phase III one-shot protocol used its reserved range; it must not be rerun. `results/phase2/completion/verification.json` remains Phase II evidence only. For current state use `docs/FINAL_HANDOFF.md`.

## Current closure navigation (Phase III)

Latest Phase II source remains R3 `c51cb9e0e3d35ea368f568b53a88559a9b7c79ae`. Phase III validation and the one-shot final evaluation subsequently ran under a separate frozen protocol; final seeds were consumed once and must never be rerun. The Phase II decision remains `RETAIN_CONTROL`; both Phase II candidates failed the frozen public execution-contribution floor. R3 detailed verification is `results/phase2/completion/verification.json`. The older root-level `results/verification.json` is a historical checkpoint and must not be used for current test counts. For current release state, use `docs/PHASE3_HANDOFF.md`, `docs/PHASE3_VERIFICATION.md`, `docs/RELEASE_CLOSURE_VERIFICATION.md`, and `results/phase3/final/decision.json`.
# Historical checkpoint note

This handoff records the Phase II completion checkpoint. Subsequent Phase III validation and the authorized one-shot held-out run are indexed in `PHASE3_HANDOFF.md`; they do not revise the Phase II `RETAIN_CONTROL` decision. The separate Phase III outcome is relative promotion of ADAPTIVE_V2 only, with negative absolute exogenous P&L and TRENDING concentration. Use the Phase III handoff and evidence index for current local release state.
