# Final local delivery report

## Project

Orchid is the candidate-facing identity for the Adversarial Market-Making Engine. It is an independent simulation project for Yubi Problem 3, not an endorsed Yubi product. The Java trading engine and Phase III evidence were preserved. The dashboard now uses the Orchid palette and product language, retains all seven views, and shows the promoted configuration and risk/attribution data from the actual engine.

## Candidate and local release

Current submission metadata identifies NAVDHA SHARMA, 23BCT0133, VIT Vellore. Historical Git authorship and older audit records were not rewritten. The configured origin matches the candidate repository, but this session did not publish the local release or verify reviewer access. Final local SHA, branch, remote SHA and status are in `deliverables/FINAL_GIT_INFO.txt`.

## Verified results

- Default sample: seed 42, promoted frozen preset, −2,856 cents net P&L, 505 filled units, deterministic replay true, both attribution residuals zero, invariants true. Latest measured command took 3.125 seconds with cached dependencies and compiled output; it is below the 180-second limit.
- `make test`: 86 Java methods, 0 failures/errors/skips; five jqwik properties and 890 generated checks.
- Dashboard tests: 6/6. TypeScript and Next production build passed.
- Compose image rebuild and startup passed on isolated ports 18091/13011 after default ports were occupied by other user containers. The host-network Maven Central workaround is described separately; this final rebuild used cached image layers.
- Playwright container QA: 23 workflows across seven views; REST/SSE, custom configuration, controls, replay, sample parity, comparison, export, mobile/tablet/desktop and disconnected states. Seven axe scans reported zero violations. The two `net::ERR_FAILED` entries were induced by the test's explicit API abort. Manual screen-reader review and visual-diff comparison were not performed.
- Submission checker: all eight sections and required header fields, 701 words of 800.

## Financial conclusion

The one-shot Phase III held-out evaluation remains unchanged: ADAPTIVE_V2 improved exogenous P&L relative to the synthetic control, while both absolute means were negative. The outcome is relative promotion only; absolute profitability is not established. More than 70% of positive paired advantage came from TRENDING, restricting broad generalization. Phase II remains `RETAIN_CONTROL`. No final seeds were accessed during this presentation pass.

## Remaining limitations

The market and exogenous reference are synthetic, no official tournament protocol was available, external reviewer permissions and the exact submission deadline/timezone require confirmation, and official submission has not occurred. A remote GitHub Actions run, manual screen-reader review and visual baseline comparison were not performed. See `docs/FINAL_AUDIT.md` and the structured verification record for scope.
