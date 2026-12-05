# Release closure tracker

Baseline inspected before correction: `68fe3c55d95f361abedfcca820cda12eb0d8ac44`, branch `main`; the tracked tree was clean. Existing R3 archives and untracked historical experiment artifacts were preserved. The initial manifest is [`results/release-closure/baseline-manifest.json`](../results/release-closure/baseline-manifest.json). Machine statuses live in [`results/release-closure/task-status.json`](../results/release-closure/task-status.json); both tables use `PASS`, `PARTIAL`, `FAIL`, `BLOCKED`, `NOT_RUN`, `NOT_APPLICABLE`, or `CONDITIONALLY_WITHHELD`.

| Fix | Status | Changed files / evidence | Tests or checks | Source checkpoint | Remaining limitation |
|---|---|---|---|---|---|
| FIX-01 promoted default | PASS | `PromotedStrategyPreset.java`; CLI, Simulator, API and dashboard defaults; frozen manifest comparison | `PromotedStrategyPresetTest`; API test; exact default/explicit replay | Correction worktree based on `68fe3c5`; final SHA in archive metadata | No consumed final seed rerun. Independent harness ZIP unavailable. |
| FIX-02 financial units | PASS | `PhaseTwoPanels.tsx`, `dashboard/lib/types.ts`, frontend unit tests | 6/6 frontend tests; fixture checks 800 doubled cents × 10 / (2 × 1,000) = 4 cents/unit; missing/zero/negative/large cases | Same correction checkpoint | No archived data changed. |
| FIX-03 quantity labels | PASS | README, analytics comparison and final report labels | Browser Analytics workflow; final decisions cross-checked | Same correction checkpoint | Synthetic normal-scenario gate is not total participation. |
| FIX-04 selection labels | PASS | Dashboard strategy labels, selected-key normalization, selected row indicators | Frontend selected-row test; real Analytics browser check | Same correction checkpoint | Promotion remains relative and candidate-specific. |
| FIX-05 ordinary output safety | PARTIAL | Makefile, `runs/`, chart output default, retired `make verify-release`/writer | `make run`, `make test`, `make benchmark`, `make charts`; 12 historical hashes unchanged | Same correction checkpoint | Detached clean-checkout acceptance is still being recorded. |
| FIX-06 reviewer evidence | PASS | Lossless validation/final gzip copies, release evidence manifest, Phase III index | Decompress-and-hash check; original bytes/counts preserved | Validation `6489405…`; final `9539696…`; correction manifest current | R2 archive still needs final checksum verification. |
| FIX-07 submission | PASS | `SUBMISSION.md`, checker, AI disclosure | 753/800 words; eight sections and header fields present | Current correction worktree | Owner must provide the actual frozen SHA during official submission. |
| FIX-08 regressions / independent suite | PARTIAL | New preset parity and 16-cell deterministic audit tests; emergency-stop case | 86 Java tests; 890 jqwik generated checks; deterministic and invariant checks pass | Current correction worktree | `AMME-independent-audit-tests.zip` was not supplied or found in Downloads; its external harness remains NOT_RUN. |
| FIX-09 dashboard/container | PASS | Dockerfiles, Compose, browser QA script and fresh screenshots | Engine healthy; 19 browser checks; seven views; zero console/axe issues | Current corrected application image | Manual screen-reader and visual-regression baseline not performed. |
| FIX-10 clean reproducibility | PARTIAL | Sample/test output path correction and release verification doc | Warm sample 4.09s, benchmark 15.89s, charts 5.28s; tests pass | Current correction worktree | Detached clean-checkout run is pending. |
| FIX-11 documentation/logs | PARTIAL | Current audit, AI log, engineering log, dashboard and handoff updates | Assessment PDF reread; current docs checked against actual outcomes | Current correction worktree | Final package status and final SHA metadata pending. |
| FIX-12 assessment audit | PARTIAL | Assessment matrix, original PDF copy, submission | PDF hash checked; 753-word eight-section checker passes | Current correction worktree | Official deadline/timezone, tournament protocol, remote access and submission remain external. |
| FIX-13 commit/packages | PARTIAL | Prior archives preserved; R2 packaging plan documented | Prior archives checksummed at baseline | Current correction worktree | Final local commit, R2 ZIP generation and ZIP/checksum verification remain pending. |

## Immutable research decisions

- Phase II remains `RETAIN_CONTROL`; its candidates failed its predeclared public execution floor.
- Phase III remains `PROMOTE ADAPTIVE_V2` relative to synthetic control under the separately frozen protocol.
- The Phase III absolute exogenous mean remains negative and absolute profitability is not established. TRENDING concentration restricts generalization.
- The held-out seed range has already been consumed once. This closure did not and must not rerun it.

See `RELEASE_CLOSURE_VERIFICATION.md` for exact commands and `FINAL_HANDOFF.md` for the owner checklist.
