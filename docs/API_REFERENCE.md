# API reference

> Phase II continuation: see [continuation guide](PHASE2_CONTINUATION.md), [task tracker](PHASE2_TASK_TRACKER.md) and [verification](PHASE2_VERIFICATION.md) for newer implementation and evidence. Earlier measurements below retain their original scope.

Local synthetic simulation only. Default bind127.0.0.1:8080; Next proxies /api to BACKEND_URL. No authentication is implemented; deploy only on trusted local hosts. Engine money/prices are integer cents, inventory whole units, virtual time is a simulation step. Statistical values are doubles, toxicity0..1. The API does not expose opposing-agent identity or future prices.

| Method / path | Request | Response |
|---|---|---|
| GET /api/health | none | status and synthetic mode |
| GET /api/state | none | DashboardState |
| GET /api/stream | EventSource | SSE event `state`, at most4Hz, reconnect after60s |
| POST /api/run | SimulationConfig JSON | started DashboardState |
| POST /api/control | `{ "action": "pause" }` | state; actions pause/resume/stop/reset/replay |
| POST /api/compare | SimulationConfig | five strategies under identical config; results summaries |
| GET /api/benchmarks | none | saved benchmark JSON or404; reference host metrics, not live latency |
| GET /api/export | none | attachment JSON current publication |

Config example: `configs/sample.json`. Seed, duration in steps, strategy, regime, latencySteps, feeBps, volatility, liquidity and defenseEnabled are explicit. Dashboard maximum20,000 steps; comparison10,000. Constructor validation rejects invalid financial/model inputs. Invalid actions return400; bounded stream/comparison capacity returns429. Malformed JSON returns400 through Spring. No permissive cross-origin policy is enabled; use Next proxy.

DashboardState contains status, config, snapshot, history, summary and error. A snapshot includes book depth, current orders, recent trades, audit events, ledger and estimator metrics. Statuses IDLE/RUNNING/PAUSED/COMPLETED/STOPPED/ERROR. Histories and recent-event lists are bounded. Statistics are observed values, not projected financial returns.

SimulationService owns an event-loop executor. Control commands serialize on the same owner. AtomicReference publishes immutable state. Stream consumers run separately in at most16 virtual I/O threads, use latest state without a growing queue, and skip intermediate updates if slow. Streaming is observational, not an audit-log transport. The API's wall-clock pacing does not enter the simulator's random stream. A paused run makes no virtual-time progress. Replay starts the same seed/config from the beginning.

Stop cancels accepted own orders, clears intentions, releases reservations and retains an inspectable terminal state; reset discards the local simulation. Neither is a live exchange cancellation protocol. CLI completes all queued simulator actions according to core shutdown semantics; see CORE_DESIGN.md.

Optional run/comparison fields: opponentWeights (enum-name weights; empty means regime schedule), opponentQuantityMultiplier, riskAversion, arrivalDecay, baseSize and fixedHalfSpread. Validated core constructors reject nonfinite/out-of-range values. The stable nine-field config and exact submitted runOptions are exported separately. diagnostics contains public toxicity evidence and recent matured offline markouts. API history is sampled to about300/capped400; it removes repetitive depth and duplicate recent event/trade arrays. Current snapshot retains live depth. Unknown JSON fields and fractional values for integer fields reject rather than silently coerce. Next compression is disabled for incremental SSE startup; see the two-second gzip regression.

## Phase II foundation

Summary adds marketObservation, publicAttribution, exogenousAttribution, carriedReferenceFills and executionRecordsPerOrderAttempt. Money fields ending in 2 use doubled cents. fillRatio is a compatibility alias; fillRate remains filled units divided by admitted units.

## Phase II additions

`GET /api/phase2` returns the compact, locally generated experiment publication or 404 when absent. `POST /api/run` accepts optional market model, trend direction, independent feature settings and candidate parameters. Live diagnostics include the captured reference, per-side intention and both attribution channels. Exact attribution totals are decimal strings representing doubled cents, avoiding JavaScript integer precision loss. The original request fields remain supported.

Optional run fields `cancellationProbability`, `externalTtl`, `repricingTicks`, `arrivalsPerStep`, `competitorPlacementLatency` and `competitorCancellationLatency` configure the synthetic market. Omitted values preserve the prior defaults. `symmetricDefense` enables the controlled symmetric candidate-A ablation.

Phase II quote diagnostics publish `quoteReasons.bid` and `quoteReasons.ask` alongside the unchanged four-field `quoteIntent`. Candidate reasons come from the applied quote rule; legacy adapters use `STRATEGY_OMITTED` for an absent side. `workingQuoteAges` identifies local resting orders and their virtual-step age. Summary fields include retained order and execution identity counts, pending economic labels and bounded audit-event count. A nonlocal exchange adapter may return an unavailable retained-order count.

## Phase III experiment evidence

`GET /api/phase3` returns the recorded validation selection and optional held-out decision from the compact checked-in result summaries. It does not run experiments or expose per-run raw results. The dashboard must treat absent decision data as unavailable and must not infer zeros. The endpoint exposes research evidence only; it is not an order or external trading API.
