# Phase III evidence index

This index separates historical Phase II findings, current local release checks and any held-out evaluation. The source archive at the latest local reviewable commit is a local artifact, not an external publication.

## Current checkpoints

| Evidence | Location | Scope |
|---|---|---|
| R3 baseline and original tree/hash record | `results/phase3/baseline-manifest.json` | R3 source `c51cb9e0e3d35ea368f568b53a88559a9b7c79ae`; Phase III work began from this reviewed baseline |
| Phase III task state | `results/phase3/task-status.json`, `docs/PHASE3_TASK_TRACKER.md` | Human/machine status and remaining work |
| Verification commands/results | `results/phase3/verification.json`, `docs/PHASE3_VERIFICATION.md` | Exact commands, return codes, source revisions and limits |
| Phase II source and strategy decision | `results/phase2/completion/verification.json`, `results/phase2/continuation/validation/selection-decision.json` | Historical completion evidence; decision `RETAIN_CONTROL` |
| Phase II candidate parameter values | `results/phase2/continuation/training/selected-candidates.json` | Configurations selected by training; no Phase III parameter search |
| Phase II validation aggregate/paired statistics | `results/phase2/continuation/validation/aggregate.json`, `results/phase2/continuation/validation/paired-differences.csv` | Historical 540-run-per-policy validation aggregate and per-run pairings |
| Compact lossless raw validation rows | `results/phase3/evidence/phase2-validation-r3-runs.jsonl.gz` | Exact gzip of historical Phase II `runs.jsonl`; byte-for-byte decompression is verified |
| Raw-data provenance/checksums | `results/phase3/evidence/phase2-validation-r3-evidence-index.json` | Raw and compressed SHA-256, source checkpoints and explicit no-final-seed statement |
| Compact experiment setup | `results/phase3/evidence/phase2-validation-r3-configuration.json`, `...configuration.jsonl`, `...manifest.json`, `...paired-differences.csv` | Preserved config, seed/run manifest and paired data copies |
| Attribution identities and summaries | `results/phase2/attribution-summary.json`, `results/phase2/completion/verification.json` | Public and exogenous channel reconciliation evidence |
| Current Docker/browser screenshots | `results/phase3/docker-views/`, `results/phase3/views/`, `results/phase3/analytics-closure.png` | Phase III release exercise artifacts; see verification JSON for exact coverage |

## Interpretation and reproduction

The R3 evaluation used 30 validation seeds, nine market regimes and two market models (540 runs per policy). Its mean P&L and execution-contribution fields are reported in `docs/PHASE2_STRATEGY_COMPARISON.md`; exact values and units must be interpreted with the `2` cents fields and published `/100` conversions in the raw manifests. Candidates failed the predeclared absolute public-reference execution-contribution floor. The historical gate was not changed after observing results.

The compressed JSONL is lossless. Verify its content with `gzip -dc results/phase3/evidence/phase2-validation-r3-runs.jsonl.gz | sha256sum` and compare against `rawRows.sha256` in the provenance JSON. Configuration and verification artifacts are referenced above. Reproduce the local deterministic sample with `make run`; this does not rerun the historical candidate experiment. Historical Phase II output is not fresh Phase III validation.

No Phase III seeds `50001–50050` or final seeds `30001–30100` were accessed. No Phase III promotion claim is made. `ADAPTIVE_CONTROL` remains selected by the historical decision.
