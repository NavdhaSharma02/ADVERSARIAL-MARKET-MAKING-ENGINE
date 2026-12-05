# Phase III handoff

> The source-run checkpoints below preserve original Phase III evidence. The latest promoted-default correction, 86-test suite, browser QA and release-package status are tracked in `RELEASE_CLOSURE_TRACKER.md`, `RELEASE_CLOSURE_VERIFICATION.md` and `FINAL_HANDOFF.md`.

## Local release state

- Starting reviewed baseline: `c51cb9e0e3d35ea368f568b53a88559a9b7c79ae` (R3).
- Final run source: `9539696f8dd461fad97a09260ab99dcfa3e715d9`; its frozen plan was committed before the run.
- Final reviewable local release commit: obtain with `git rev-parse HEAD`; the archive verification JSON and delivery message record the actual value because a commit cannot contain its own SHA.
- Selected strategy: `ADAPTIVE_V2` under the separate Phase III prospective protocol. The Phase II historical decision remains `RETAIN_CONTROL`.
- Phase III result: relative `PROMOTE`; absolute profitability is not established. Mean exogenous P&L and its confidence interval are negative. TRENDING concentration exceeds 70% of positive paired advantage.
- The final seed range 30001–30100 was used once by the frozen final runner and must not be rerun or used for further tuning.
- Worktree includes unrelated pre-existing untracked Phase II evidence. It is preserved; only explicit intentional release files are committed.

## Evidence

Read [`PHASE3_EVIDENCE_INDEX.md`](PHASE3_EVIDENCE_INDEX.md) first, then [`PHASE3_VERIFICATION.md`](PHASE3_VERIFICATION.md), `results/phase3/task-status.json`, validation/final JSON decisions, aggregates, paired CSV and raw JSONL. The complete ZIP contains both raw experiments and Git history; the review ZIP contains concise evidence and source diff without the large run JSONL.

## Commands

`make run`, `make test`, `make benchmark`; `docker compose up --build`; `make dashboard`. Do not execute `scripts/run_phase3_final.py` again. No push or official submission has occurred. The candidate must verify remote repository permissions, official deadline/timezone and submission instructions before external submission. Official Yubi adapter specifications remain unavailable.

## Remaining limits

This is a local simulation research project, not real-market deployment. Absolute returns are negative, the exogenous reference is synthetic, market calibration is limited, manual screen-reader and visual-diff baseline checks were not performed, and owner technical mastery is not certified by agent-run evidence.

## Final correction-cycle disposition

The application now uses the field-matched `PHASE3_PROMOTED_ADAPTIVE_V2` preset by default. Same-seed default and explicit-promoted simulations match exactly; generic constructor defaults remain unchanged. Latest source, clean-checkout run, test totals, screenshots and R2 archives are tracked by `RELEASE_CLOSURE_VERIFICATION.md`, `RELEASE_CLOSURE_TRACKER.md` and `AMME-Final-Archive-Verification-R2.json`. These current documents supersede the release metadata above after correction; experimental source revisions and historical results do not change.
