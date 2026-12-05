# Adversarial Market-Making Engine Dashboard

> Phase II continuation: see [continuation guide](PHASE2_CONTINUATION.md), [task tracker](PHASE2_TASK_TRACKER.md) and [verification](PHASE2_VERIFICATION.md) for newer implementation and evidence. Earlier measurements below retain their original scope.

The dashboard is a Next.js App Router application in `dashboard/`. It uses React, TypeScript, Tailwind CSS and Recharts, with a dark-plum interface, responsive navigation, tabular numeric typography and green/red execution colors. A subtle mauve and violet radial background, softly lit panels and restrained pink highlights add depth without reducing data contrast. All observations and comparison outcomes come from the Java API. There are no sample market series, synthetic summary metrics or fallback results.

The interface uses the full name Adversarial Market-Making Engine. AMME remains the repository acronym in package names and historical artifacts. The interface is simulation-only and is not endorsed by Yubi. The theme uses centralized CSS variables; its primary accent is `#E5BDDF`, with separate positive, negative and warning colors.

## Run

```sh
cd dashboard
nvm use
npm ci
npm run dev
```

Open `http://localhost:3000`. The Java API must be running separately. `next.config.ts` rewrites all same-origin `/api/:path*` requests to `BACKEND_URL`, defaulting to `http://127.0.0.1:8080`. To change it, copy `.env.example` to `.env.local` and set the backend origin. Restart development after changing it; rebuild production because Next.js records rewrites during the build. Do not put credentials in this variable.

```sh
npm run typecheck
npm run build
npm start
```

Webpack is selected explicitly for development and production. This also supports the constrained verification environment where dependencies and build output live behind symlinks outside the checkout.

## Views and behavior

| View                     | Function                                                                                                                                                      |
| ------------------------ | ------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| Trading Overview         | Actual portfolio equity, P&L, inventory, quote history, execution counts and book depth.                                                                      |
| Market Terminal          | Bid/ask quotes, book levels, trades and active orders. Trade side is labeled **Aggressor**, including when `ours` is true.                                    |
| Strategy Laboratory      | Run configuration, opposing-agent selection, strategy parameters, all-five-strategy comparison and a numeric metric selector populated from actual summaries. |
| Market Intelligence      | Toxicity, imbalance, volatility, regime and the current snapshot event journal.                                                                               |
| Risk & Exposure          | Cash reservations, inventory, capital, drawdown and engine risk status.                                                                                       |
| Performance Analytics    | Equity, realized/unrealized P&L, fees, counts and scalar engine summary fields.                                                                               |
| Execution Audit & Replay | Local history scrubbing, event filtering, snapshot inspection and engine replay.                                                                              |

Run, pause, resume, stop, reset, replay, compare, health and JSON export call the documented API endpoints. Reset also restores the form defaults and clears local comparison/filter/replay selections. Buttons reflect the current engine state and pending commands. A disconnected stream retains the last real observations, identifies them as disconnected and reconnects automatically. Reconnect replaces the stream and aborts the initial state request. Missing values display an em dash. Empty charts and tables explain that data is unavailable. Request failures remain visible instead of being overwritten by the next successful SSE update. Requests have a two-minute timeout; comparisons display a pending state while the backend computes.

The initial state is fetched from `GET /api/state`; subsequent immutable states arrive through the SSE `state` event from `GET /api/stream`. React closes the stream and aborts the initial fetch on cleanup. The initial HTTP response cannot overwrite a newer stream event. The UI retains at most 2,000 history observations and disables chart animation for streaming updates.

`POST /api/run` and `POST /api/compare` send the form configuration. `POST /api/control` sends `{ "action": "pause|resume|stop|reset|replay" }` with the chosen action. `GET /api/export` is downloaded as `adversarial-market-making-engine-simulation.json`; no local summary is substituted. Health reads `GET /api/health` and shows the returned payload.

## Configuration contract

Baseline defaults: seed `42`, duration `2000` steps, strategy `ADAPTIVE_V2` with frozen preset `PHASE3_PROMOTED_ADAPTIVE_V2`, regime `MIXED`, latency `2` steps, fee `1` basis point, volatility `2`, liquidity `30` units and defense enabled. All eight baseline and adaptive strategies and all nine supported regimes are available in labeled selectors. Inputs reject non-finite values, negative fees/volatility and invalid step/unit counts before requests are sent. The backend remains authoritative for its limits.

Additional optional request fields are:

| Field                        | Default | UI                                                           |
| ---------------------------- | ------- | ------------------------------------------------------------ |
| `opponentWeights`            | `{}`    | Regime schedule, or a single selected agent with weight `1`. |
| `opponentQuantityMultiplier` | `1`     | Positive opposing order quantity multiplier.                 |
| `riskAversion`               | `0.05`  | Positive strategy risk aversion.                             |
| `arrivalDecay`               | `0.5`   | Positive arrival decay.                                      |
| `baseSize`                   | `5`     | Positive integer order size in units.                        |
| `fixedHalfSpread`            | `3`     | Positive integer half spread in cents.                       |

Opponent choices are `NOISE`, `MOMENTUM`, `CONTRARIAN`, `INFORMED`, `SWEEPER`, `COMPETING_MARKET_MAKER`, `REGIME_SWITCHER`, `SPOOFER` and `QUOTE_STUFFER`. An empty weights object delegates agent scheduling to the selected regime. The master toxicity-defense flag, directional-defense option and toxicity-sizing option are distinct fields. Directional and size options may be explicitly enabled independently; the UI labels this relationship. The independent risk gate is always active. The default ADAPTIVE_V2 configuration matches `PHASE3_PROMOTED_ADAPTIVE_V2`; changing any frozen strategy option marks it custom. SSE updates do not replace the editable form. Active configuration displays only what the backend reports.

Prices, cash, equity, P&L, fees, reservations and monetary drawdown are integer cents and display divided by 100. Inventory and quantities remain units. Toxicity is rendered as a percentage of the reported 0–1 estimate. Time is the engine's virtual step, never a wall-clock timestamp. Zero or null working quotes display as absent and are omitted from quote curves. Known monetary summary keys receive currency conversion; other scalar metrics display exactly as reported without inferring unprovided Sharpe ratios, throughput or units. Nested summary values are not flattened or invented.

## Dependencies and verification

Direct dependencies are pinned exactly with `package-lock.json`: Next.js `16.5.0`, React/React DOM/React Is `19.3.1`, Recharts `3.11.3`, Tailwind CSS/PostCSS plugin `4.3.5`, TypeScript `5.9.3`, Node types `26.6.11`, React types `19.3.3` and React DOM types `19.3.0`. The tested runtime is Node `26.13.1` with npm `12.2.3` (Node version recorded in `.nvmrc`); the package engine requires Node 22 or later.

Current official Next.js installation/rewrites documentation and React effect cleanup documentation were consulted through Context7. Package versions and peer compatibility were checked against the npm registry. References: [Next.js installation](https://nextjs.org/docs/app/getting-started/installation), [external rewrites](https://nextjs.org/docs/app/api-reference/config/next-config-js/rewrites), [React effect cleanup](https://react.dev/reference/react/useEffect).

Verification covers a clean `npm ci`, strict `npm run typecheck` and `npm run build`. A production server smoke check returned HTTP 200. Container-backed browser integration for the current full-name presentation is recorded in the release verification artifacts; historical QA evidence is not substituted for that run.

For this disk-constrained implementation session only, dependencies are in `/tmp/amme-dashboard-deps/node_modules`, build output is in `/tmp/amme-dashboard-next/.next` and ignored checkout symlinks point there. A sibling `node_modules` symlink in `/tmp/amme-dashboard-next` lets generated server modules resolve Next.js. These are disposable local artifacts and are excluded from Git. A normal checkout uses ordinary `npm ci` and `.next` directories.

## Final container-backed verification
The previous release QA used actual Compose images and browser-qa.mjs across all seven views, configuration, pause/resume/stop, replay, comparison, slider, export and disconnection. Manual screen-reader checks and prior visual baseline comparisons remain unperformed; no full accessibility claim.

Historical screenshots remain in `docs/screenshots`. Current screenshots are under `deliverables/screenshots/` and show the actual seeded engine or saved experiment evidence. Analytics also loads /api/benchmarks as a clearly labeled saved host artifact, not live latency; its rows include observed throughput, p99 and environment. Risk exposes available/reserved cash and actual order/position notional. Fill rate is filled units divided by admitted order units, including subsequently canceled remainders; execution-records/attempts is a separate diagnostic.

Current API snapshot carries live depth/recent events; history is compacted and sampled to about300/capped400 observations. Matured10-step markouts and public toxicity evidence arrive through diagnostics. Undefined values render as em dashes. Next compression is disabled to prevent idle SSE buffering. Container BACKEND_URL is set at build time because rewrites are compiled. See API_REFERENCE for full contracts and AI_ASSISTANCE_LOG for the real integration failures corrected.

## Phase II foundation

At the foundation checkpoint, attribution was present in backend run summaries and the quantitative dashboard extensions were pending. The continuation section below describes their implementation.

## Phase II continuation

Trading Overview includes the exact doubled-cent attribution waterfall with public and offline exogenous reference choices. Market Terminal and Execution Audit & Replay display quote intentions and reference metadata. Market Intelligence shows heuristic side risks, empirical estimates and economic censoring counts. Performance Analytics reads saved screening and subsequent completed stages through `/api/phase2`. Both experimental candidates, market model and independent controls are selectable in Strategy Laboratory. Run `python3 scripts/publish_phase2.py` after completed stages to refresh the compact publication. Browser evidence and screenshots for this continuation are in `results/phase2/continuation`.

The laboratory also exposes external cancellation, lifetime, repricing, arrival intensity and separate competitor placement and cancellation delays. The adversarial view shows estimator buckets, eligible markout statistics and synthetic-label confusion counts. Live quote diagnostics include working-order age and whether each intention side was omitted.

The completion screenshots show [quote reasons](screenshots/phase2-quote-reasons.png) and [validation analytics](screenshots/phase2-analytics.png) from the running container. A test opened 16 unread direct SSE streams, received HTTP 429 for a seventeenth, and completed an identical-seed 100-step run with matching cash, inventory, equity, fees and fill count. Its baseline and saturated wall times are recorded in `results/phase2/completion/stream-backpressure.json`; the short shared-host test is not a production capacity guarantee.

## Phase III decision panel

The Analytics view now reads the local `/api/phase3` recorded evidence endpoint. It shows the frozen validation outcome and one-shot held-out decision, per-unit public/exogenous execution contribution, activity, inventory/drawdown context, and explicit negative absolute-profitability status. Missing and failed response states are visible rather than replaced with zero values. Strategy Laboratory defaults to the frozen `PHASE3_PROMOTED_ADAPTIVE_V2` preset; all historical and experimental strategies remain selectable. Container-backed browser QA and screenshots are indexed in the release verification artifacts.
# Final release correction note — 2026-12-05

The actual corrected Compose application was rebuilt and launched on host ports 18088/13006 because the standard ports were occupied by existing containers. `dashboard/tests/phase3-container-qa.mjs` passed 19 checks covering REST/SSE connection, promoted default and reset, custom settings, all seven views, pause/resume/stop, deterministic replay, saved Phase III gate/result display, value reconciliation, comparison/export/audit controls, responsive 375px/768px layouts and disconnected state. All seven axe scans reported zero violations and browser console errors were zero. Fresh screenshots and the machine report are in `results/release-closure/browser-screenshots/` and `results/release-closure/browser-qa.json`. Manual screen-reader and visual-baseline regression remain unperformed.


## Current presentation and QA

This release preserves the seven connected views and applies the AMME terminal palette from CSS tokens. `isPromotedPreset()` also compares `defenseEnabled`; flipping that effective flag or any promoted option makes the form custom. The toxicity-defense master flag is distinct from independently selectable directional spread and adverse sizing, and the independent risk gate remains active.

Fresh screenshot package: `../deliverables/screenshots/`. Final Docker-backed browser record: `../deliverables/browser-qa.json`. It records 23 workflows, zero unexpected browser console errors, and seven axe scans with no violations. The test deliberately aborts API requests during disconnect coverage, so two expected `net::ERR_FAILED` messages are stored separately. No visual-diff baseline existed and no manual screen-reader review was done.
