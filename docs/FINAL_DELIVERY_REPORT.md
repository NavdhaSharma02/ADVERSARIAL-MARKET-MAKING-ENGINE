# Final local delivery report

This report is the current Phase III correction-cycle summary. The archived Phase II and Phase III reports retain their original source revisions and results. The final package verification record is `AMME-Final-Archive-Verification-R2.json` beside the ZIP files; it records the actual local commit and archive SHA-256 values. The complete archive includes the verified Git bundle and source diff; the review archive contains the key summaries and is smaller.

## Release corrections

- The default `ADAPTIVE_V2` path now uses `PHASE3_PROMOTED_ADAPTIVE_V2`; generic and explicit configurations remain available.
- The default sample reproduces the frozen promoted output: −2,856 cents net P&L and 505 filled units. Explicit generic parameters reproduce −3,076 cents and 1,234 units for the same seed/configuration. The new regression also compares complete replay results.
- Historical Phase II execution reporting converts doubled-cent values exactly once and shows unavailable metrics instead of zero for missing or undefined inputs.
- Total quantity and normal-scenario quantity have separate labels and ratios. Historical Phase II remains `RETAIN_CONTROL`; Phase III relative promotion remains `PROMOTE ADAPTIVE_V2`.
- `make run`, `make benchmark`, `make charts`, and tests write generated output under ignored `runs/` or build directories. The obsolete `make verify-release` target and its stale writer were retired.
- Raw Phase III validation and final JSONL are preserved as lossless gzip copies with byte counts and raw/compressed checksums.

## Financial result

The one-shot Phase III held-out decision remains unchanged. ADAPTIVE_V2 mean exogenous net P&L was −4,870.72 cents/run (95% seed-block interval −5,934.96 to −3,813.74), compared with −14,017.92 cents for control. The paired improvement was +9,147.19 cents (95% interval +9,034.00 to +9,263.06). Absolute profitability was not established; TRENDING concentration restricts generalization. The consumed final seeds were not rerun during this correction.

## Current verification

The current full Java suite reports 86 tests, zero failures/errors/skips, with five jqwik properties and 890 generated checks. The dashboard suite reports six unit tests. TypeScript, the production build, Docker engine verification, REST/SSE and the seven-view container browser workflow passed. The browser suite reported no console errors and no automated axe violations; visual regression has no prior baseline and manual screen-reader review was not performed. Exact commands, source revisions and timing records are in `docs/RELEASE_CLOSURE_VERIFICATION.md` and `results/release-closure/verification.json`.

In the clean detached release checkout, the first source build/sample completed in 3.408 seconds with Maven dependencies warm; the warm repeat took 2.035 seconds. `make test` took 7.886 seconds, benchmark 13.351 seconds, and charts 8.320 seconds. An empty Maven-cache timing is not claimed for this revision. The ordinary sample remains below 180 seconds.

## Boundaries

The project is a deterministic local synthetic simulation. The official Yubi adapter protocol, coordinator-confirmed deadline/timezone, external repository permissions and official submission remain external. No remote push or submission was performed. See `docs/FINAL_HANDOFF.md` for owner actions.
