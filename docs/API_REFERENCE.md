# API reference

Local synthetic simulation only. Default bind127.0.0.1:8080; Next proxies /api to BACKEND_URL. No authentication is implemented; deploy only on trusted local hosts. Engine money/prices are integer cents, inventory whole units, virtual time is a simulation step. Statistical values are doubles, toxicity0..1. The API does not expose opposing-agent identity or future prices.

| Method / path | Request | Response |
|---|---|---|
| GET /api/health | none | status and synthetic mode |
| GET /api/state | none | DashboardState |
| GET /api/stream | EventSource | SSE event `state`, at most4Hz, reconnect after60s |
| POST /api/run | SimulationConfig JSON | started DashboardState |
| POST /api/control | `{ "action": "pause" }` | state; actions pause/resume/stop/reset/replay |
| POST /api/compare | SimulationConfig | five strategies under identical config; results summaries |
| GET /api/export | none | attachment JSON current publication |

Config example: `configs/sample.json`. Seed, duration in steps, strategy, regime, latencySteps, feeBps, volatility, liquidity and defenseEnabled are explicit. Dashboard maximum20,000 steps; comparison10,000. Constructor validation rejects invalid financial/model inputs. Invalid actions return400; bounded stream/comparison capacity returns429. Malformed JSON returns400 through Spring. No permissive cross-origin policy is enabled; use Next proxy.

DashboardState contains status, config, snapshot, history, summary and error. A snapshot includes book depth, current orders, recent trades, audit events, ledger and estimator metrics. Statuses IDLE/RUNNING/PAUSED/COMPLETED/STOPPED/ERROR. Histories and recent-event lists are bounded. Statistics are observed values, not projected financial returns.

SimulationService owns an event-loop executor. Control commands serialize on the same owner. AtomicReference publishes immutable state. Stream consumers run separately in at most16 virtual I/O threads, use latest state without a growing queue, and skip intermediate updates if slow. Streaming is observational, not an audit-log transport. The API's wall-clock pacing does not enter the simulator's random stream. A paused run makes no virtual-time progress. Replay starts the same seed/config from the beginning.

Stop currently halts progress and retains an inspectable simulated state; reset discards the local simulation. These are not live exchange cancellation guarantees. CLI completes all queued simulator actions according to core shutdown semantics; see CORE_DESIGN.md.
