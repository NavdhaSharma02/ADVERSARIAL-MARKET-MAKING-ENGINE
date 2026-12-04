# Phase II experiment protocol

> This section records the foundation checkpoint. For the continuation and validation decision, see [Phase II continuation](PHASE2_CONTINUATION.md) and [verification](PHASE2_VERIFICATION.md).

The existing-strategy attribution diagnostic reuses the exact Phase I benchmark harness and seed schedule to measure all five existing strategies under the same corrected observation policy. Its outputs live under results/phase2. This diagnostic is outside candidate selection.

Candidate choices, grids, screening, training, validation, stress tests and promotion gates are governed by sections 16–24 of the consolidated specification included in the review package. Candidate work has not reached screening. No frozen candidate exists and the reserved final split has not been run. The legacy schedule is distinct from the prescribed Phase II candidate splits.

## Final split enforcement

The runner requires the reserved final seed range, a freeze whose plan hash and source revision match, and every recorded validation gate to be true. It then atomically creates `final-evaluation-consumed.txt` beside the freeze before starting execution. A second claim fails. A run that fails after the claim is kept as consumed for review because it may have exposed final outcomes. This local mechanism is a workflow control, and a user with filesystem access can alter files. No final claim exists for the current retain-control decision.
