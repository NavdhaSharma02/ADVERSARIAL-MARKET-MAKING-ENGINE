# Release closure verification

This is the current correction-cycle verification record; older `PHASE2_*` and Phase III records retain the revision and scope for which they were created. The authoritative machine-readable record is [`results/release-closure/verification.json`](../results/release-closure/verification.json). The sample output is local-only under ignored `runs/` and the sample configuration is `configs/sample.json`.

## Commands run in the correction workspace

| Check | Command / environment | Result |
|---|---|---|
| Full Java suite and submission checker | `time make test`; Java 21.0.12.1+1, Maven Wrapper 3.9.11 | PASS; 86 tests, 0 failures/errors/skips; five jqwik properties, 890 generated checks; submission checker 753/800 words. |
| Promoted replay parity | Included in `PromotedStrategyPresetTest` | PASS; default and explicit promoted outputs match; promoted −2,856 cents/505 units; generic −3,076 cents/1,234 units. |
| Release scenario matrix | `PromotedReleaseAuditTest` within `make test` | PASS; 16 configurations across both market models, four regimes, ± trend, increased latency and fees; deterministic repeat and invariants checked; emergency stop checked. |
| Dashboard unit tests | `npm test` in `dashboard/` | PASS; 6/6. |
| TypeScript | `npm run typecheck` after production build completed | PASS. An earlier concurrent build/typecheck attempt raced over `.next/types`; it was rerun sequentially and passed. |
| Production dashboard build | `npm run build` in `dashboard/` | PASS; Next.js 16.5.0 production build. |
| Sample evaluation | `time make run` | PASS; 2,000 steps, invariant flag true, deterministic replay true, effective promoted config reported; 4.09 seconds with compiled dependencies. |
| Benchmark | `time make benchmark` | PASS; synthetic development benchmark saved under ignored `runs/benchmark.json`; 15.89 seconds. Historical `results/benchmark.json` unchanged. |
| Charts | `time make charts` | PASS; charts generated under ignored `runs/charts/`; 5.28 seconds using pinned local plotting environment. |
| Docker | `docker compose up --build -d` | Both images built. Default ports were occupied, so runtime was repeated on ports 18088/13006; engine healthy and dashboard HTTP 200. Stack then shut down. |
| Browser QA | `dashboard/tests/phase3-container-qa.mjs`, Playwright Chromium, Compose on ports 18088/13006 | PASS; 19 workflow checks, 7 views, responsive 375/768, REST/SSE, reset/default/custom config, pause/resume/stop, replay/export/comparison and disconnect state; no console errors; zero axe violations. Screenshots in `results/release-closure/browser-screenshots/`. |
| Submission structure/word count | `python3 scripts/check_submission.py` | PASS; 753/800 words and all required sections/header fields. |
| Historical evidence preservation | SHA-256 comparison against `baseline-manifest.json` | PASS; 12 recorded historical artifact hashes matched after sample, test, benchmark and chart commands. |
| Independent reviewer ZIP | Search of supplied attachment and `~/Downloads` | BLOCKED / NOT_RUN; `AMME-independent-audit-tests.zip` was not present. No test harness was fabricated. |

The browser QA first exposed two QA-script assumptions: a label selector was too strict and case-sensitive text checks assumed mixed-case table headings. The selectors/assertions were corrected; the complete final workflow passed. The actual product DOM showed the frozen queue option and the saved Phase III results. See `AI_ASSISTANCE_LOG.md` for the audit trail.

## Clean-checkout acceptance

The clean detached checkout check is recorded in `results/release-closure/verification.json` with the release source SHA, baseline `git status --porcelain`, `make run`, `make test`, `make benchmark`, post-run status and historical artifact hashes. Cold-source/warm-dependency and warm repeat timings are reported separately. Do not infer an empty Maven-cache result from a warm dependency cache.

## Unperformed and external

- No Phase III final seed was rerun; the frozen final range has already been consumed once.
- No manual screen-reader or visual-regression baseline review was performed.
- No official Yubi protocol, tournament credentials, deadline/timezone confirmation or remote reviewer access was available.
- `make verify-release` is retired; `scripts/final_verify.py` prints a non-writing retirement notice and exits 2. This is intentional, not a failed current verification command.
