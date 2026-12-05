# Phase III verification

> The records below describe the frozen validation/final experiment source revisions. The current release-correction verification is separate: see `RELEASE_CLOSURE_VERIFICATION.md` and `results/release-closure/verification.json`. Final seeds remain consumed and were not rerun.

This record distinguishes executed Phase III experiment runs from release checks. All experiment inputs are synthetic and all financial values use integer cents internally. The Phase II decision remains historical `RETAIN_CONTROL`; the separate prospective Phase III protocol selected `ADAPTIVE_V2` relative to its synthetic control. No real-world profitability or Yubi tournament compatibility is established.

## Source and environment

- R3 reviewed baseline: `c51cb9e0e3d35ea368f568b53a88559a9b7c79ae`.
- Phase III source used for validation: `6489405fff9d7b45eea5b6b5ebfb88716390a1f9`.
- Source used for one-shot final evaluation: `9539696f8dd461fad97a09260ab99dcfa3e715d9`.
- Frozen final plan committed before evaluation: `4f76261a1b0ad54f418f2b579a1f07de8f6f4939`.
- Java 21.0.12.1+1-LTS, Maven 3.9.11, Node 26.13.1/npm 12.2.3; Linux amd64, 12 logical processors; Docker 29.10.1 / Compose 5.8.1.
- Dashboard browser: Playwright 1.62.1, local Chromium and axe-core 4.11.1.

## Experiment execution and independent checks

| Check | Command / source | Result |
|---|---|---|
| Phase III validation | `JAVA_HOME=… python scripts/run_phase3_validation.py --workers 4` at source `6489405…` | Exit 0, 4,000 runs (4 strategies × 20 scenario cells × 50 seeds), 75.04 s. Raw JSONL SHA-256 `c7b4f142219351f6e882bb83f8e2448b4ac350645f27dc643cb6093dc0fc3a05`. |
| Validation analysis | `python scripts/analyze_phase3_validation.py` | Exit 0. 4,000 rows match frozen plan; all invariants and both attribution identities pass; 1,000 path groups agree across strategies; 50 complete seed blocks; final range not read. |
| Validation replay | `python scripts/analyze_phase3_validation.py` plus frozen replay records | Four policies replayed independently with exact summary equality; replay and experiment use only eligible public inputs. |
| Phase III held-out final | `JAVA_HOME=… python scripts/run_phase3_final.py` at source `9539696…` | Exit 0, 14,000 runs (7 strategies × 20 cells × 100 seeds), 212.79 s. Raw JSONL SHA-256 `ad985557d1480aab846e6c9cd1791f0dd0cc2687c61fde1b5bc852153ee98142`. One-shot marker recorded. |
| Final analysis | `python scripts/analyze_phase3_final.py` | Exit 0. Exact 14,000 frozen rows, invariants, both attribution identities and 2,000 complete exogenous path groups verified. Final seed results were not rerun for replay. |
| Core regression | `make test` | Exit 0; 79 JUnit test methods, 0 failures/errors/skips; 5 jqwik properties, 890 generated checks. `scripts/check_submission.py` passed at the run revision. |
| Frontend unit tests | `cd dashboard && npm test` | Exit 0; 3 passed, 0 failed. |
| Frontend typecheck/build | `cd dashboard && npm run typecheck`; `BACKEND_URL=http://127.0.0.1:18090 npm run build` | Exit 0 for both; production build included TypeScript validation. |
| Container | `docker compose … build`, then Compose up at host ports 18090/13006 | Engine became healthy. Dashboard `/api/state` and `/api/phase3` returned actual simulation and experiment data. A first Docker build failed when the builder lacked experiment decision files; Docker context was corrected to include only the two compact decision JSON files, then the image built successfully. |
| Browser QA | `node tests/phase3-container-qa.mjs` against Compose at `http://127.0.0.1:13006` | Exit 0; REST/SSE, invalid config rejection, run/pause/resume/stop, option delivery, replay, seven views, actual comparison, equity reconciliation, export, mobile widths, error state. Zero console errors and zero axe violations. Screenshots in `results/phase3/phase3-final-views/`. Visual comparison is inconclusive because no prior baseline exists; no manual screen-reader audit. |
| Sample command | `make run` | Exit 0 in 2.39 s warm in the current working tree, 2,000 steps; exact replay and invariants true; writes ignored `runs/sample.json`. The exact final documentation/evidence commit `e59399aa37575958c95583995d0f7d594e7353ec` was checked in a clean detached worktree. Warm-Maven-cache `make run` took 3.520 s, `make test` 7.548 s, and `make benchmark` 13.509 s. The same application source, at preceding tested source checkpoint `cce47ed53a6b76c2ceb7db5af2231478815532fd`, took 26.169 s for `make run` with an isolated initially empty Maven artifact repository; it was 2.373 s warm. All were below 180 seconds. Five historical hashes matched, and the worktree remained clean after all three commands. |
| Ordinary benchmark command | `make benchmark` | Exit 0 in 14.04 s warm; writes ignored `runs/benchmark.json`. This is the small built-in synthetic benchmark, not the Phase III experiment. |

The automated browser suite initially had an exact-label locator that failed because the strategy label contains its option text. The locator was changed to target the unique select containing option value `ADAPTIVE_FIXED`; the full browser suite then passed. A first combined `make run` timing wrapper used unavailable `/usr/bin/time` and was rerun with Bash's built-in timer; this did not execute the sample on the failed attempt.

## Quantitative outcome

Validation selected `ADAPTIVE_V2` for the held-out test under the prospective Phase III gates. The one-shot final outcome is `PROMOTE` **relative to ADAPTIVE_CONTROL**. Mean exogenous net P&L was −4,870.72 cents/run for V2 (95% seed-block CI −5,934.96 to −3,813.74) and −14,017.92 cents/run for control. The paired improvement was +9,147.19 cents/run (95% CI +9,034.00 to +9,263.06). Both absolute means are negative; the experiment therefore does not establish an absolutely profitable market maker.

V2 public net execution contribution was 2.5158 cents/filled unit versus 2.1244 for control; exogenous execution contribution was −1.8453 versus −1.8195 (difference within the predeclared 0.1-cent tolerance). It traded 201,775 versus 411,445 units (49.0%); mean absolute active inventory was 5.62 versus 13.90 and p95 drawdown was 0.0688 versus 0.1013. More than 70% of positive paired advantage came from TRENDING, so broad generalization is restricted. Full aggregates, paired differences and exact gates are in `results/phase3/{validation,final}/`.

## Current app/release correction

For corrected app-default parity, the 86-test suite, 16-case promoted audit matrix, clean-checkout preservation, browser run, updated screenshots and final package checksums, use `RELEASE_CLOSURE_VERIFICATION.md` and `results/release-closure/verification.json`. The final protocol is one-shot and was not rerun during the correction cycle.

## Release gaps

Release commands were rerun in a clean detached checkout; the exact source/tested revision and timings are recorded above and in `results/phase3/verification.json`. Review archives are created after the final closure commit. Official tournament rules/API, deadline/timezone, external repository permissions and official submission are unavailable or unverified. Docker bridge DNS failed in an earlier build; host-network builds passed. The CI/UI test environment does not certify real-market execution, absolute profitability, a visual-diff baseline, manual accessibility or formal verification.
