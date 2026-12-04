# Phase II verification and delivery

The financial foundation and existing-strategy attribution diagnostic are delivered at source checkpoint `6337feb4e57677853a61f947ae1726d632028ca4`. The tested production source is equivalent across the final test, diagnostic, cold and warm builds, isolated containers and profiling. The final Maven run also includes the added standalone markout fixture and separates the test engines into distinct report classes.

- 55 Java test methods, including five hand-computed attribution fixtures and 890 generated property checks across the property suite. Zero failures, errors or skips on corrected source.
- Two expiry regressions failed as expected on the Phase I revision. The corrected amendment contract passes both.
- Cold-cache `make run` completed in 53.71 seconds and warm in 7.99 seconds on the installed Java 21 host. The original 600-word submission check passes. Phase I results were checksummed and preserved.
- Container build, startup, HTTP, SSE and seven-view browser QA passed on isolated local ports after retrying the build with host networking to bypass container DNS failure. The original Compose file was not changed. Axe recorded zero violations. Manual screen-reader and visual comparison against an earlier Phase II baseline were not performed.
- Three JMH fixtures completed two forks of five measurement iterations each. Means were 1,381.107 μs for the complete simulation fixture, 0.453 μs for FIFO matching including construction, and 0.076 μs for the ledger round trip. These observations are from a shared host. The first profiling attempt lost its classpath during a parallel clean. The isolated retry produced a valid JFR and exact financial summary parity.
- 2,000 steps: median 67,941 steps/s and median per-run p99 of 19.918 μs.
- 20,000 steps: median 58,464 steps/s and median per-run p99 of 23.875 μs.

At the foundation checkpoint, only run-duration scaling had been executed. The later continuation measurements, candidate validation and dashboard checks are recorded below. Foundation evidence appears in results/phase2/verification.json.

The official tournament adapter remains blocked on missing Yubi protocol and asset rules. Phase II candidate selection is incomplete. No candidate was frozen or promoted, and no held-out candidate results exist. The source checkpoint and documentation commits are local. The frozen Phase I submission evidence is retained.

## Continuation verification in progress

The corrected scheduler source checkpoint is `4ad0924`. Maven Surefire reports 68 tests, zero failures, errors or skips in the recorded `results/phase2/continuation/checkpoint-b-r2.log` run. Corrected screening contains 300 rows and the experiment driver verifies both attribution identities and shared exogenous path fingerprints before writing its aggregate. Both candidates were selected for training. Earlier scheduler results are preserved separately and excluded from the new selection.

The updated dashboard passed production build and TypeScript checks. The actual browser report `results/phase2/continuation/browser-qa.json` records the seven-view workflow, responsive checks and automated accessibility findings. `candidates-browser-qa.json` records selection and completion of both candidates with persistent liquidity. These checks use local synthetic data. Validation and stress completed with exact attribution checks and deterministic replay. Both candidates failed the public execution-contribution gate. Systems profiling, container retest and final packaging are ongoing.

The ablation matrix completed 1,440 runs. The systems matrix completed 35 runs with a single worker and verified per-run invariants. It varies actual arrival events at fixed duration, and includes a separate 20,000-step duration case. Full results and counts are stored under `results/phase2/continuation/ablations` and `systems`.

`make run` passed in an isolated build tree in 10.24 seconds with a fresh target directory and populated Maven cache, then 7.27 seconds warm. Network-free cold dependency download timing is not represented by these two measurements. Docker Compose built and started an isolated stack, with healthy engine and Phase II publication served through the dashboard proxy. Candidate browser checks exercised both strategies and submitted candidate-specific parameter changes. The browser report does not constitute a manual screen-reader audit.

An independent streaming audit re-read 27,841 saved rows across 17 current artifacts. It recomputed both valuation identities, checked each artifact checksum and count, compared paired exogenous path fingerprints, and found zero errors. The retain-control decision has no final raw files. A fresh JFR profile produced a 13-second recording and a summary with 209 recorded young collections in that profiled workload. JFR event counts describe this recording and do not establish peak retained heap. The first failed profile attempt is preserved separately.

The last `make test` passed and the frontend test suite passed all three tests, followed by TypeScript checking. The final test report is `results/phase2/continuation/verification.json`. The JMH and JFR artifacts, failed profiling attempt, isolated build logs, browser screenshots and container logs are preserved alongside the raw experiment records.
