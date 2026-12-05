# Adversarial Market-Making Engine final handoff

## Local application

Run the deterministic promoted sample with `make run`. It writes to ignored `runs/sample.json`, selects `PHASE3_PROMOTED_ADAPTIVE_V2`, and reproduces −2,856 cents net P&L on 505 filled units with exact attribution reconciliation and passing invariants. It requires Java 21 and locally available Maven dependencies; no credentials or market feed are used.

Run the connected app with `docker compose up --build`, then open `http://localhost:3000`. This host has other AMME containers occupying default ports, so the final Compose QA used `AMME_ENGINE_PORT=18091 AMME_DASHBOARD_PORT=13011`. Docker image build and startup passed on those isolated ports. Stop the current project with `AMME_ENGINE_PORT=18091 AMME_DASHBOARD_PORT=13011 docker compose down`.

## Decisions and evidence

- Product: Adversarial Market-Making Engine. AMME remains the repository acronym in Java package names and experiment evidence.
- Candidate identity used in current submission material: Navdha Sharma, 23BCT0133, VIT Vellore.
- Current sample uses the frozen `PHASE3_PROMOTED_ADAPTIVE_V2` configuration. Phase III selected ADAPTIVE_V2 relative to synthetic control; absolute profitability and broad generalization are not established. Phase II remains `RETAIN_CONTROL`.
- The final held-out seeds were used once by the frozen experiment and were not rerun during presentation work.
- Java tests: 86 methods, 0 failures/errors/skips; five jqwik properties and 890 generated checks. Frontend: six tests, typecheck and production build passed. Browser QA: 23 workflows, seven views, seven axe scans without violations; final report at `deliverables/browser-qa.json`.
- Final local SHA and remote status: `deliverables/FINAL_GIT_INFO.txt`. The repository page is public, but the remote `main` is at `675d7cd0d4709bb58c4dba897b92881e8341d0dd`; the final local SHA is 49 commits ahead and not published. The commit does not embed its own SHA.
- Supplementary ZIPs and their payload checks are indexed in `deliverables/README.md` and `ORCHID-Archive-Verification.json`: `ORCHID-Source.zip`, `ORCHID-Reviewer-Evidence.zip`, and `ORCHID-Complete-Delivery.zip`.

## Owner actions

Before submission, confirm the coordinator's accepted frozen-SHA convention and the official deadline date/timezone, publish the final commit if authorized, then confirm that the published repository exposes it and submit through the official channel. The configured repository page is publicly visible, but its final release commit is not there. No push or official submission was performed. The Yubi tournament API/protocol remains unavailable; tournament compatibility is unverified.

Study order: `docs/MARKET_MAKING_FROM_SCRATCH.md`, `docs/FINANCIAL_MATHEMATICS.md`, `docs/COMPLETE_PROJECT_GUIDE.md`, `docs/CODEBASE_MAP.md`, `docs/STRATEGY_DESIGN.md`, `docs/INVARIANTS.md`, `docs/BENCHMARKS.md`, `docs/TECHNICAL_DEFENSE.md`.
