# Engineering log

## 2026-12-04 — Assessment and environment
- Read all four pages using pdftotext; recorded ambiguous numbering and undated Sunday cutoff.
- Inspected clean main branch, initial commit 675d7cd; repository initially only README.md.
- Graph project home-aayushdwivedi-Projects-AMME, generation 2026-12-03T19:41:14Z, Tier 2; no code symbols found; source inspection confirms initial README only.
- Java/Maven absent from PATH; Node 26.13.1, npm 12.2.3 and Docker 29.10.1 present. Toolchain setup and reproducibility remain to verify.
- Created initial traceability matrix before implementation. No benchmark or correctness claims yet.

## Core implementation and integration
- Isolated worktrees produced the Java core, Next terminal and primary-source research. Parent supplied Maven/build/API/evaluation interfaces. Java21 was discovered outside PATH; Maven3.9.11 wrapper was generated and SHA256-pinned.
- Core delivered FIFO matching, funded average-cost ledger, independent reservations, seeded simulator, baselines/adaptive strategies, seven required opponents plus defensive extras, public weighted touch, configurable parameters and initial26-method/590-case evidence. Parent integrated and reindexed source.
- Added strict external DTOs, one-owner REST controls, immutable latest-state SSE, root system tests, multiseed/scale/calibration/JMH/JFR harnesses and pinned Docker/Actions configuration. No Spring code enters the financial packages.

## Independent audit and actual corrections
- Separate read-only review reproduced extreme passive sell settlement overflow, aggregate depth overflow, repeated volatility-clock decay and mixture-summary order variation. Parent corrected these and added counterexample regressions; no error story was manufactured.
- Parent found undefined ratio0, UI fee omission/drawdown units, strict JSON coercion ambiguity, missing emergency cancellation semantics and added actual tests. New fee/depth buffers invalidated an old test's assumption of exact adaptive-off/AS equality; observed quote mismatch was diagnosed and the intended buffer behavior tested.
- Browser idle startup exposed gzip-buffered SSE (10 header bytes vs2232 direct bytes/2s). Compression disabled; direct/proxy/browser regressions now pass. Browser harness also needed an explicit axe context and state-aware waits; those harness mistakes were corrected.
- Actual axe found low-contrast labels and non-focusable scrolling tables; contrast/focus corrected and seven-view retest has0 violations. Manual screen-reader and previous-baseline visual checks remain unperformed.

## Containers, empirical evaluation and final checks
- Disk initially had about266MiB free; task dependencies used temporary paths. Docker initially failed with no-space, then later available disk allowed retry. A second real packaging failure (next:not found after COPY) was traced to the separate context missing .dockerignore; fixed and rebuilt. Compose build/start/health and container HTTP/SSE/browser workflows passed.
- Evaluated225 main strategy/regime/seed rows plus54 opponent/ablation/cost/latency rows and six scale runs. Preserved losses and negative buy-and-hold excess, rather than selecting favorable seeds. Filled100k stress and JFR/JMH executed. An exploratory overlapping JMH/profile run had incomplete forks and was discarded; sequential final run has two complete forks/ten measurements per operation.
- Final sequential verification records43 Java methods,690 generated property checks,3 frontend regressions, four independent JVM replay, profile/unprofile financial summary parity, all system/scenario/submission checks and seven-view browser evidence. Actual commands/durations are in verification.json.
- Documentation, traceability, mathematical examples, ADRs, source map, interview/defense/resume material and truthful AI audit were maintained during implementation and aligned at delivery. SUBMISSION word count is automatically checked. No credentials, real-money connection or remote push were used.
- Remaining external work: coordinator calendar cutoff/reviewer repository access/frozen SHA submission and official tournament specification. Optional historical replay, real-data calibration, durable recovery and production hardening remain explicit limitations.

## Verified implementation checkpoint
- Committed the verified implementation/evidence as15bf9fc590eeaf44b69b153f0ebffb3ae4c2ed67, with no push. Final documentation/measurement packaging follows in a separate commit. SUBMISSION identifies this reviewed base, while the actual final frozen SHA is supplied separately to avoid self-reference.
- Repeated the cold/warm experiment against the verified implementation checkpoint with empty distribution/artifact caches:36.08s/7.33s, both exit0. Preserved initial77.83s/16.77s as separate observations; OS/network caches and host contention are not controlled.
- Final live dashboard benchmark artifact was synchronized to the preserved host JSON and equality verified.

## Phase II foundation

Phase II matched the reviewed starting revision, reran the baseline, reproduced expiry defects on an isolated Phase I copy and corrected reference timing and attribution at the Java checkpoint. New outputs live under results/phase2. Initial Docker build hit a container DNS failure. A concurrent clean also invalidated an exploratory profiling attempt, so profiling was retried in an isolated tree.

## Phase II continuation — 2026-12-04

- Added explicit fill-reference eligibility and fixed-horizon censoring, coherent arrival observations, independent quote intentions, two experimental candidates, persistent liquidity, queue-preserving refresh and protected experiment splits. Regression fixtures cover delayed delivery, pre-match multi-fill references, censoring and replay.
- The first pilot and screening completed, but inspection found that due acknowledgements could follow random flow in a step. Those outputs and the interrupted training are retained under `results/phase2/continuation/superseded-scheduler/`. Corrected the scheduler and reran on source checkpoint `4ad0924`. The corrected Maven regression run reported 68 tests, zero failures, errors or skips.
- Corrected screening ran 300 rows across 10 seeds and retained both candidates for training. Training and validation are pending completion. No final seeds have been consumed at this point.
- The first build of the new attribution display exposed TypeScript's ES2020 bigint literal restriction. Replaced literals with `BigInt(...)`; subsequent typecheck passed and a production build completed. A duplicate concurrently started build encountered Next's build lock.
- Corrected screening, bounded training, validation and stress completed at simulation source checkpoint `4ad0924`. Both candidates failed the predeclared public execution-contribution floor. Validation recorded `RETAIN_CONTROL`; no final seed was accessed. The raw rows, plans, selection and replay evidence are preserved under `results/phase2/continuation`.
- Completed the 1,440-run feature ablation and the 35-run single-worker systems matrix. The fixed-duration arrival cases record 2,000, 10,000 and 20,000 opposing arrivals. Ran `make run` from an isolated fresh build directory using a populated Maven cache in 10.24 seconds, and a warm repeat in 7.27 seconds, both exit zero.
- Built and started an isolated Docker Compose stack on ports 18081/13001. The engine health endpoint and dashboard proxy's Phase II publication returned successfully. Added candidate parameter controls and reran the candidate-specific browser flow, including actual request payload assertions.
- The versioned JMH run completed two forks and ten measurements per operation. An initial JFR invocation from the isolated build tree referenced a missing `target/classpath.txt` and failed with `NoClassDefFoundError` for Jackson. The failure log and recording were preserved. Retried with the generated JMH classpath, which includes the application dependencies.

## Phase II completion work

Added API and laboratory controls for external cancellation probability, order lifetime, repricing distance, arrival intensity and separate competitor placement and cancellation latency. Explicit competitor cancellation captures the existing order IDs at the intention step and cancels only those IDs on delivery. The null options retain the previous model behavior. Added fixtures for delayed placement and cancellation, and replayed six existing validation cases across both market models and all three policies. The saved financial summaries matched after excluding the newly introduced null configuration fields. Added a symmetric defense ablation using the magnitude of signed flow on both sides, with a numerical regression. Full Java suite: 71 tests, zero failures, errors or skips. Frontend tests and typecheck passed.
- The first expanded defense ablation ran 1,560 cases but failed its plan equality check because two new optional fields were serialized as null only in the output. Preserved that attempt under `ablations-schema-mismatch`; added the fields to planned configurations and reran successfully. The replacement covers directional, symmetric and disabled defense. A separate 360-run stress-seed matrix measured competing-maker latency. All 1,620 prior validation runs were replayed on the new defaults, with identical summaries after excluding newly added default configuration fields. An independent audit checked the 1,920 accepted new experimental rows with no reconciliation, checksum or paired-path errors.
- Added a one-use final-evaluation claim and required every validation gate before it can be created. Tests reject incomplete gate manifests and repeated claims. The final split remains unconsumed. Added retained order/execution identity, pending label and bounded audit counts. The first build failed at the exchange adapter boundary; the optional adapter diagnostic and local implementation corrected it.
- The dashboard previously reported omitted quote sides without the specific rule. Added `QuoteDecision`, preserving the four-field `QuoteIntent` contract, and explicit candidate-side reasons. Added numerical regression checks for stale references, inventory limits and protective-spread limits.
