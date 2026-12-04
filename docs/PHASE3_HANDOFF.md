# Phase III handoff — mandatory closure checkpoint

## Current state

- Reviewed R3 baseline: `c51cb9e0e3d35ea368f568b53a88559a9b7c79ae`.
- Source checkout used for clean Part A verification: `0233dff66f63478c89be4efbd8699a7552a352ef` on `main`.
- The user confirmed flexible timing and authorized the bounded Phase III experiment. This handoff was written before candidate changes and before any Phase III or held-out seed access.
- Historical selected strategy remains `ADAPTIVE_CONTROL`; Phase II candidate decision remains `RETAIN_CONTROL` because both candidates failed the frozen absolute public execution-contribution floor.
- No final seeds `30001–30100` have been accessed. No new validation seeds `50001–50050` have been accessed.

## Start with these records

1. [Task tracker](PHASE3_TASK_TRACKER.md) for III-01 through III-15.
2. [Verification](PHASE3_VERIFICATION.md) and [`results/phase3/verification.json`](../results/phase3/verification.json) for actual Phase A checks, command times and environment.
3. [Evidence index](PHASE3_EVIDENCE_INDEX.md) for compressed historical Phase II raw data, configurations, summaries and checksums.
4. [Phase II decision](../results/phase2/continuation/validation/selection-decision.json) and [candidate comparison](PHASE2_STRATEGY_COMPARISON.md).
5. [Engineering log](ENGINEERING_LOG.md) and [AI audit](AI_ASSISTANCE_LOG.md) for reproduced errors, corrections and attribution of work.

## Phase A verification checkpoint

The clean detached worktree at `0233dff` passed `make run` (4.153 s), `make test` (75 Java tests; 890 jqwik generated cases; 0 failures/errors/skips) and `make benchmark` (14.690 s). The sample took 4.153 s with Maven dependencies cached; historical empty-cache evidence is 78.03 s. All five historical artifact hashes matched the baseline manifest and the detached worktree stayed clean.

The actual default `docker compose up --build -d` path built and started both services in 37.436 s. REST/SSE, API state, run controls, replay, comparison, export, seven dashboard views, responsive layouts, disconnect state and axe scans passed. The local report has no console errors or automated axe violations. Manual screen-reader review and visual regression against a prior baseline remain outstanding.

Docker bridge DNS initially blocked Maven resolution; pinned host-network image builds passed, and the exact default Compose stack later also built and started successfully using cached layers. See the evidence logs for the initial failure and successful retries. This is a tested local environment, not a guarantee for other networks.

## Authorized remaining work

Proceed with III-07–III-09 only after committing this Part A checkpoint. Use the owner-selected R3 parameters, fix the legacy inventory/toxicity quantity composition only in `ADAPTIVE_FIXED`, model equal positive/negative trending under both market models, freeze the exact acceptance rules and configuration hashes, then run the predeclared validation seeds once. Do not access final seeds unless a candidate qualifies. Keep Phase II historical data and decisions unchanged.

After experiments, rerun affected verification, update every current-state document and machine tracker, create a final local commit, then generate and verify the final complete/review archives. No push, external publication or official submission has been authorized. The official Yubi protocol, exact coordinator calendar cutoff and reviewer access remain unresolved.
