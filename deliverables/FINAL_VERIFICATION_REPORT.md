# Final verification report — Orchid local release

Tested application source: `d89c58e0db1b0603ec1501199bcd82d3d9ec3633`.

## Verified

- Java/Maven: `make test` passed 86 test methods, 0 failures/errors/skips; jqwik ran five properties and 890 generated checks.
- Sample: clean source/build-output run 3.579 seconds with cached Maven artifacts; warm run 2.151 seconds. Seed-42 sample: −2,856 cents net P&L, 505 filled units, deterministic replay and invariants true, attribution residuals zero.
- Benchmark/charts: `make benchmark` 14.559 seconds; `make charts` 8.512 seconds; output stayed under ignored `runs/`.
- Frontend from clean checkout: `npm ci` 3.608 seconds; `npm test` 6/6 (0.225 seconds); typecheck 2.055 seconds; Next production build 12.233 seconds.
- Docker and actual browser: Compose built and ran on isolated ports 18091/13011. Playwright covered 23 workflows across seven views, REST/SSE, replay, responsive widths, configuration and disconnected state. Seven axe scans found zero violations; no unexpected console errors. Screenshots are in `deliverables/screenshots/`.
- Safety: clean checkout status remained empty after ordinary commands. All 12 protected historical result hashes match. Submission checker passed 703/800 words and all eight sections.

## Limits

Maven dependencies were cached for the first source build; no empty dependency-cache cold timing is claimed. Two network errors in browser logs were expected from deliberate request-abort testing. No prior visual comparison baseline or manual screen-reader audit exists. Static Hallmark lint passed with zero FAIL/WARN; its render mode was not run because `puppeteer-core` was unavailable. No new financial experiment was run. The frozen Phase III decision is relative `PROMOTE ADAPTIVE_V2`; absolute exogenous P&L remains negative, so absolute profitability is not established. Official tournament API, external reviewer access, remote push, and official submission remain unverified/not performed.

Per-command details and limitations: [`results/orchid-final/verification.json`](../results/orchid-final/verification.json). Browser report: [`browser-qa.json`](browser-qa.json).

Local release packages: `../ORCHID-Source.zip`, `../ORCHID-Reviewer-Evidence.zip`, and `../ORCHID-Complete-Delivery.zip`. Their source revision, archive sizes, payload counts, SHA-256 values, source-patch application check and Git bundle verification are in `../ORCHID-Archive-Verification.json`.
