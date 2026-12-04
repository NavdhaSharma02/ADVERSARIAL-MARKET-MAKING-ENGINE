# Phase III verification — mandatory Part A checkpoint

This record covers the mandatory Phase III closure work through the dashboard/reviewer-evidence checkpoint. It is not the final post-experiment release audit. The clean source checkout tested was `0233dff66f63478c89be4efbd8699a7552a352ef`; it is based on reviewed R3 `c51cb9e0e3d35ea368f568b53a88559a9b7c79ae`. The persistent browser test harness and documentation/evidence changes were added after the clean Java run; Java production sources were unchanged. Re-run all relevant checks after Phase III candidate changes.

## Environment

- Java: OpenJDK 21.0.12.1+1-LTS; Linux amd64, 12 logical processors; sample JVM heap 512 MiB.
- Node/npm: 26.13.1 / 12.2.3.
- Docker/Compose: 29.10.1 / 5.8.1.
- Browser: Playwright 1.62.1 with local Chromium; axe-core 4.11.1.
- The clean detached worktree used the populated Maven distribution/artifact caches. The reported 4.153-second `make run` is therefore a warm-dependency-cache timing, not a cold-download claim. The historical empty-Maven-cache R3 run is 78.03 seconds, below the 180-second requirement.

## Recorded checks

| Exact command | Exit / time | Result and artifact |
|---|---:|---|
| `make run` in `/tmp/amme-phase3-release-0233dff` | 0 / 4.153 s | 2,000 synthetic steps; invariants and deterministic replay true; output only to ignored `runs/sample.json`. Log: `results/phase3/evidence/make-run-release-0233dff.log`. |
| `make test` in `/tmp/amme-phase3-release-0233dff` | 0 / 11.752 s | 75 Java methods; 0 failures/errors/skips; 5 jqwik properties / 890 generated checks; submission checker passed on the then-current 591-word text. Log: `results/phase3/evidence/make-test-release-0233dff.log`. |
| `make benchmark` in `/tmp/amme-phase3-release-0233dff` | 0 / 14.690 s | Wrote only ignored `runs/benchmark.json`. Log: `results/phase3/evidence/make-benchmark-release-0233dff.log`. |
| SHA-256 comparison for `results/benchmark.json`, `calibration.json`, `strategy-summary.csv`, root `verification.json`, and Phase II completion verification | 0 | All five match `results/phase3/baseline-manifest.json`; clean detached worktree remained clean after run/test/benchmark. |
| `python3 scripts/check_submission.py` | 0 | Current submission is 612/800 words; all eight sections/header fields present. |
| Local Markdown-link sweep of 55 Markdown files | 0 | Zero missing local targets. External links were not fetched. |
| `docker build --network=host -t amme-phase3-engine:local .` | 0 / 0.500 s warm cache | Engine image built from pinned Java/Maven bases. |
| Dashboard `docker build --network=host --build-arg BACKEND_URL=http://engine:8080 -f dashboard.Dockerfile -t amme-phase3-compose-dashboard:local ./dashboard` | 0 / 31.295 s | `npm ci`, production Next build and TypeScript build pass. |
| `docker compose -p amme-phase3-default up --build -d` | 0 / 37.436 s | Both containers started; `/api/health` reported `ok`, proxied `/api/state` reported `IDLE`. Details: `results/phase3/evidence/default-compose-startup-check.json`. |
| `npm test` inside pinned dashboard image | 0 / 5.788 s | 3 tests passed, 0 failures/skips. |
| `npm run typecheck` in disposable root-run dashboard image | 0 / 3.006 s | TypeScript pass. A non-root test invocation failed to write root-owned `/app/tsconfig.tsbuildinfo`; image production build itself passed type checking. Both outcomes are preserved in `results/phase3/evidence/`. |
| `node tests/phase3-container-qa.mjs` against the default Compose stack | 0 / 16.459 s | 14 workflow checks, all 7 views, zero console errors and zero automated axe violations; actual screenshots in `results/phase3/default-compose-views/`, report `results/phase3/default-compose-browser-qa.json`. |
| Re-read supplied PDF via `pdfinfo`/`pdftotext` and full extracted text | 0 | Four pages; SHA-256 is recorded in `docs/ASSESSMENT_REQUIREMENTS.md`. |

`results/phase3/verification.json` records commands, work directories, source checkpoint, test counts, failure attempts, artifacts and limitations in machine-readable form. The first bridge-network Docker build failed because that builder could not resolve Maven Central. The host could resolve it; host-network builds passed. The first manually created browser network also omitted a service alias; after adding the Compose-equivalent alias, the full manual-stack test passed. The default Compose stack then passed without that workaround. No failed attempt is counted as a pass.

## Dashboard coverage and limits

The automated flow checked REST/SSE, rejection of invalid duration, run/pause/resume/stop, reserved-order cleanup, parameter delivery, deterministic replay, all seven views, equity/P&L reconciliation, five-strategy comparison, audit slider/search/JSON export, 375px and 768px overflow, and disconnected/error state. Axe scanned each view and reported zero automated violations. There is no previous image baseline, no manual screen-reader review, and no web-vitals benchmark.

## Experiment and release boundaries

The historical Phase II decision remains `RETAIN_CONTROL`; its complete result evidence and compressed raw validation data are indexed at `docs/PHASE3_EVIDENCE_INDEX.md`. At this checkpoint no Phase III validation or final seeds were accessed. The owner subsequently authorized the bounded experiment because the timing constraint is flexible. The experiment still needs its frozen source/protocol checkpoint and full tests before seed `50001–50050` can be read. Final seeds `30001–30100` remain withheld unless a candidate qualifies.

The standard Compose build/start and browser path is verified locally. Manual screen-reader audit, official Yubi tournament API/rules, external repository access, and official submission remain outside local verification.
