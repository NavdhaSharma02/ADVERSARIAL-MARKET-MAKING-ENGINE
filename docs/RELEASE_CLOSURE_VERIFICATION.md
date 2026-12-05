# Release closure verification

## Orchid final verification addendum (2026-12-05)

This addendum supersedes the R2 current-state claims below for the Orchid submission package. Historical R2 records remain intact. Final application source was verified at `d89c58e0db1b0603ec1501199bcd82d3d9ec3633` in a detached clean checkout at `/tmp/orchid-release-clean`; no source-code changes were made after that checkout. The final local delivery commit may contain verification and package status documentation only. Machine records are in [`results/orchid-final/verification.json`](../results/orchid-final/verification.json).

The isolated checkout passed `make clean && make run` (3.579 s first build with Maven dependencies cached), then `make run` (2.151 s warm), `make test` (8.811 s), `make benchmark` (14.559 s), `make charts` (8.512 s), `npm ci` (3.608 s), `npm test` (6/6, 0.225 s), TypeScript checking (2.055 s), and Next production build (12.233 s). The submission checker passed at 703/800 words. Maven reports 86 test methods with zero failures/errors/skips and five jqwik properties with 890 generated checks. Ordinary outputs went under ignored `runs/`; clean checkout `git status --porcelain --untracked-files=all` was empty afterward. All 12 hashes in `baseline-manifest.json` matched.

The final Orchid dashboard was also exercised against the actual Docker Compose services on isolated ports 18091/13011 (the default engine port was occupied). The final browser report is [`deliverables/browser-qa.json`](../deliverables/browser-qa.json): 23 workflows, all seven views, REST/SSE, configuration, replay, responsive widths 375/768/1280, disconnect state, and seven automated axe scans with zero violations. There were no unexpected console errors; two network errors were expected from an intentional API-abort test. Fresh screenshots are in `deliverables/screenshots/`. Visual-regression comparison is inconclusive because no prior baseline existed; manual screen-reader testing was not done. Compose was shut down after the test.

The Docker image build and startup passed on isolated ports; default ports were unavailable due to a separate existing local stack. Sloplint's static pass had zero FAIL and zero WARN, but its render mode was NOT_RUN because `puppeteer-core` was unavailable. No claim is made for an empty Maven-cache cold run. No new held-out financial experiment was conducted; the existing frozen decision remains `PROMOTE ADAPTIVE_V2` relative to control, with negative absolute exogenous P&L, so absolute profitability is not established. No official tournament protocol, external reviewer access, remote push, or submission was verified.

This is the current correction-cycle record. The tested application source is `01d81a0e50b357cd3b87c648ad60f20855f15af2`, a detached checkout based on reviewed revision `68fe3c55d95f361abedfcca820cda12eb0d8ac44`. Per-command machine records, including environment, exit status, time, evidence and limitations, are in [`results/release-closure/verification.json`](../results/release-closure/verification.json). This documentation update does not change application code.

## Clean detached checkout

The checkout was created at `/tmp/amme-release-r2-checkout`. Java was 21.0.12.1+1-LTS with Maven Wrapper 3.9.11; Node was 26.13.1 with npm 12.2.3; Docker was 29.10.1 with Compose 5.8.1. The host was Linux x86_64 with 12 logical CPUs and a 512 MiB Java heap. Maven artifacts were cached, while the detached target/build output was clean. Therefore the first sample is a cold source/build-directory run with warm dependencies, not an empty Maven-cache measurement.

| Command | Exit | Elapsed | Result/evidence |
|---|---:|---:|---|
| `make clean` | 0 | 1.135 s | Fresh ignored build output removed; `logs/make-clean.log` |
| `make run` (first source build) | 0 | 3.408 s | Promoted preset; invariants and deterministic replay true; `logs/make-run-cold.log` |
| `make run` (warm) | 0 | 2.035 s | Same sample; `logs/make-run-warm.log` |
| `make test` | 0 | 7.886 s | 86 test methods, 0 failures/errors/skips; 5 jqwik properties, 890 generated checks; `logs/make-test-clean-checkout.log` |
| `make benchmark` | 0 | 13.351 s | Actual synthetic benchmark written to ignored `runs/benchmark.json`; `logs/make-benchmark.log` |
| `make charts` | 0 | 8.320 s | Charts generated under ignored `runs/charts/`; `logs/make-charts.log` |
| `npm ci` | 0 | 3.780 s | Lockfile install, zero reported vulnerabilities; `logs/npm-ci.log` |
| `npm test` | 0 | 0.278 s | 6/6 passed; `logs/npm-test.log` |
| `npm run typecheck` | 0 | 2.612 s | Sequential typecheck; `logs/npm-typecheck.log` |
| `npm run build` | 0 | 15.897 s | Next.js 16.5.0 production build; `logs/npm-build.log` |

The clean-checkout sample is well below the Yubi three-minute limit. It uses local synthetic input and requires no credentials or external market data. No empty Maven dependency-cache timing is claimed for this source revision.

## Docker and browser

The clean-checkout default bridge build failed because its builder could not resolve `repo.maven.apache.org`; the exact failure is preserved in `logs/docker-compose-bridge-failure.log`. Retrying the existing images with host networking succeeded: engine image build (53.080 s, including Maven verification) and dashboard image build (27.973 s). Compose started on isolated ports in 6.347 s; engine health passed and dashboard returned HTTP 200. The stack was stopped. Logs: `docker-engine-host-network-build.log`, `docker-dashboard-host-network-build.log`, `compose-start.log`, and `compose-down.log`.

Playwright Chromium QA against the actual container stack passed 19 workflows across all seven views in 16.987 s. It covered REST/SSE, promoted defaults, custom/reset config, pause/resume/stop, replay, comparison, export, disconnect, and 375/768px layouts. Browser console errors: 0; automated axe violations: 0. The report and new actual screenshots are under `results/release-closure/clean-checkout-browser-qa.json` and `clean-checkout-screenshots/`. A manual screen-reader review and a visual-regression comparison against a prior baseline were not performed.

## Historical evidence and final-seed protection

All 12 SHA-256 values in `results/release-closure/baseline-manifest.json` matched after the ordinary sample, test, benchmark and chart commands. The detached checkout's tracked status remained clean; generated output was ignored. The captured blank porcelain output is in `results/release-closure/clean-checkout-status.json`. Current hashes are repeated in `verification.json`. No Phase III held-out final seed was rerun; the one-shot dataset remains consumed and unchanged.

## Preset and financial regression evidence

`PromotedStrategyPresetTest` matches the frozen manifest field-for-field. On the recorded seed-42, 2,000-step synthetic configuration, application-default and explicit promoted configuration both produce −2,856 cents and 505 filled units; explicit generic parameters produce −3,076 cents and 1,234 units. This sample parity is a configuration regression, not a profitability estimate. Six frontend tests cover doubled-cent conversion, missing values and candidate selection. The original raw Phase III validation/final records remain byte-identical after lossless decompression using `results/phase3/evidence/release-closure/manifest.json`.

## Not run or limited

- The optional external `AMME-independent-audit-tests.zip` was not present, so that independent harness is `NOT_RUN`.
- The old `make verify-release` target is intentionally retired. Its script emits a non-writing retirement notice and exits nonzero; it is not a current verification command.
- No final-seed rerun, official tournament adapter test, remote push or official submission was performed.
- The dashboard's accessibility scan is automated evidence only, not a formal accessibility certification.

The task-level status vocabulary and dispositions are in [`RELEASE_CLOSURE_TRACKER.md`](RELEASE_CLOSURE_TRACKER.md) and [`results/release-closure/task-status.json`](../results/release-closure/task-status.json).

## Archive verification

The complete and compact R2 archives were generated from the final local source checkpoint. ZIP CRC, every payload SHA-256, archive SHA-256, source-diff provenance, and Git history bundle verification passed. The review archive is smaller than the complete archive. Exact commit, byte sizes, payload counts, checksums and required-file assertions are in [`AMME-Final-Archive-Verification-R2.json`](../AMME-Final-Archive-Verification-R2.json), generated outside Git to avoid commit self-reference. The R2 files do not overwrite the earlier archives.
