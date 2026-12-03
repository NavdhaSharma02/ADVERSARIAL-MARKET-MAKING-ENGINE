# Assessment requirements and traceability

Primary source: **Yubi Engineering Campus Challenge: Guidelines & Protocol**, supplied four-page PDF, read in full on 2026-12-04. The PDF is not redistributed without permission. This matrix separates assessment mandates from the much more detailed project brief. Status is initially PENDING and must be replaced with observed evidence.

## Assessment matrix

| Exact requirement (short quotation) / page | Interpretation and implementation | Source / tests / verification | Status / limitations |
|---|---|---|---|
| “Adversarial Market-Making Agent” (1) | Java quoting strategies resilient to adverse selection; compare net performance honestly | strategy/, simulation/; scenario suite; `make benchmark` | PENDING; profitability not guaranteed |
| “real-time leaderboard” / live final (1) | Design replaceable adapter; no official wire protocol supplied | adapter/; docs/TOURNAMENT_INTEGRATION.md | BLOCKED: tournament API, rules, dataset, credentials absent |
| “Sunday, 5:00 PM IST” (1–2) | Freeze exact coordinator-approved SHA before cutoff | SUBMISSION.md; git log | BLOCKED: calendar date unspecified; confirm with coordinator; no push authorized |
| Candidate, roll, problem identifier, repository URL, frozen SHA (1–2) | Aayush Dwivedi, 24BCT0058, VIT Vellore; Problem 3 | SUBMISSION.md | PENDING; repository accessibility and frozen SHA need final user review |
| Root README.md, SUBMISSION.md, Dockerfile, src/, tests/ (2) | Preserve schema with meaningful executable tests | root structure; `make test` | PENDING |
| “within 3 minutes” (2) | Build + sample evaluation + invariant check; separately measure cold and warm caches | Makefile; results/build-timings.json; `make run` | PENDING; downloads included in cold measurement |
| “Strict Dependency Pinning” (2) | Maven wrapper, exact versions, npm lockfile, container digests | pom.xml; .mvn/; dashboard/package-lock.json; Dockerfile | PENDING |
| “Empirical Proof via Invariant Verification” (2) | Unit/property/system tests with ledger, risk, matching assertions | src/test/; tests/; `make test` | PENDING |
| “Dynamic & Adversarial Generalization” (2) | General equations and independent seeds, stress and opposing agents | scenarios; benchmark raw outputs | PENDING |
| “Codebase Freeze post-5:00 PM IST” (2) | Never push frozen submission after deadline | deployment and submission instructions | PENDING: no deadline date or frozen branch supplied |
| “800 words max” (3) | Exact eight sections + required header | SUBMISSION.md; scripts/check_submission.py | PENDING |
| Sections 1–5: problem, use case, UI, architecture, invariants (3) | Explain actual implementation and limitations | SUBMISSION.md + linked detailed docs | PENDING |
| Section 6: quantitative results + environment assumptions (3) | Actual financial/system results and reproducible commands | results/; docs/BENCHMARKS.md | PENDING |
| Section 7: trade-offs and 10× bottlenecks (3) | Measure 1×/10×; distinguish measured limits from proposals | benchmarks/; docs/SCALABILITY.md | PENDING |
| Section 8: AI tools and genuine flawed logic diagnosis (3) | Contemporaneous truthful audit; regression tests for real issues | docs/AI_ASSISTANCE_LOG.md | PENDING; no error story fabricated |
| Correctness 35%, rigor 25%, performance 20%, defense 20% (4) | Prioritize invariants and evidence; prepare student explanations | docs/INVARIANTS.md; TECHNICAL_DEFENSE.md | PENDING |

## Inconsistencies and missing specifications

The submission-channel example calls Problem 4 a Low-Latency Smart Order Router, but the actual list names Problem 4 AI Voice Agent Safety. Invariant examples mention Problems 7 and 10, which do not exist in the five-problem list, and associate double-fills with Problem 4. These are illustrative examples, not extra requirements. We select **Problem 3 — Adversarial Market-Making Agent**.

No official tournament interface, asset model, lot/tick rules, shorting rules, latency protocol or evaluation dataset is supplied. Synthetic simulation assumptions must be explicit. The Sunday deadline lacks a calendar date. The prompt requests a dashboard and extensive educational documentation beyond the PDF; these remain project requirements.

## Extended project acceptance groups

| Brief requirement group | Planned implementation and evidence | Status |
|---|---|---|
| Fixed-point FIFO book, matching, amendments, lifecycle, expiry, STP | domain/orderbook/matching + unit/property tests | PENDING |
| Seeded discrete events, regimes, latency, fairness, replay | simulation + deterministic replay tests | PENDING |
| Four baselines + adaptive strategy, volatility, microprice, toxicity | strategy and analytics + independent mathematical tests | PENDING |
| Seven opposing behaviors and defensive ablations | adversarial + scenario benchmark | PENDING |
| Independent reserved-capital risk gate, idempotent ledger | risk/accounting + adversarial tests | PENDING |
| Seven connected dashboard views, controls, streaming, error states | dashboard + API integration/browser tests/screenshots | PENDING |
| Multiseed scenario matrix, calibration separation, 10×, JMH/JFR | benchmarks and results with environment metadata | PENDING |
| Local one-command evaluation and full-stack containers, CI | Makefile/Docker/Actions and actual commands | PENDING |
| Learning guides, ADRs, interview/defense/resume and final audit | docs/ alongside implementation | PENDING |
