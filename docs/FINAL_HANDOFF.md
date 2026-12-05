# Final handoff

## Run the selected strategy

From the repository root, run:

```bash
make run
```

This executes the deterministic 2,000-step synthetic sample using `PHASE3_PROMOTED_ADAPTIVE_V2`, prints the effective ADAPTIVE_V2 parameters and feature options, verifies invariants and deterministic replay, and writes `runs/sample.json` under an ignored local output directory. `results/phase3/final/frozen-manifest.json` is the configuration authority. Java source centralizes it in `PromotedStrategyPreset`; the CLI/API and dashboard expose effective values. To inspect the default HTTP state while running the stack, use `GET /api/state` and inspect `runOptions.strategyPreset`, `candidateA`, `features`, and strategy parameters.

Start the connected dashboard with:

```bash
docker compose up --build
```

The default local URLs are dashboard `http://localhost:3000` and engine `http://localhost:8080`. Stop with `docker compose down`. If those ports are occupied, set `AMME_ENGINE_PORT` and `AMME_DASHBOARD_PORT` to unused host ports.

## Release state

- Historical Phase II decision: `RETAIN_CONTROL`.
- Phase III held-out decision: `PROMOTE ADAPTIVE_V2` relative to the tested synthetic control.
- Absolute profitability: not established; both absolute exogenous means are negative.
- Final seed range: consumed once under the frozen plan; do not rerun or use for tuning.
- Local source and archive SHAs: see `AMME-Final-Archive-Verification-R2.json` after packaging. A commit cannot contain its own final hash.
- No push or official submission has occurred.

## Owner actions

The owner must confirm the official deadline and timezone, verify repository URL and reviewer permissions, check coordinator instructions for frozen commit SHA convention, then submit through the official channel. Official tournament protocol and compatibility remain unavailable. Study the project in this order: `docs/MARKET_MAKING_FROM_SCRATCH.md`, `docs/FINANCIAL_MATHEMATICS.md`, `docs/COMPLETE_PROJECT_GUIDE.md`, `docs/CODEBASE_MAP.md`, `docs/STRATEGY_DESIGN.md`, `docs/INVARIANTS.md`, `docs/BENCHMARKS.md`, then `docs/TECHNICAL_DEFENSE.md`.

## Evidence navigation

- Current corrections and statuses: `docs/RELEASE_CLOSURE_TRACKER.md` and `results/release-closure/task-status.json`.
- Current check details: `docs/RELEASE_CLOSURE_VERIFICATION.md` and `results/release-closure/verification.json`.
- Phase III raw evidence/provenance: `docs/PHASE3_EVIDENCE_INDEX.md` and `results/phase3/evidence/release-closure/manifest.json`.
- Financial decision: `results/phase3/final/decision.json`.
- Review packages: `AMME-Final-Complete-R2.zip`, `AMME-Final-Review-R2.zip`, with the external checksum record `AMME-Final-Archive-Verification-R2.json`.
