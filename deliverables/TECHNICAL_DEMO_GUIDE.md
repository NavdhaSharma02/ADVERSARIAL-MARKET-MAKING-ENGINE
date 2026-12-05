# Orchid technical demo guide

## Start

At repository root, run `make run` to show the frozen 2,000-step sample and its actual summary. It prints the promoted preset, integer-cent P&L, filled units, deterministic replay and invariant outcomes, and writes to ignored `runs/sample.json`.

For the dashboard run `docker compose up --build`; if a port is occupied, choose unused ports with `AMME_ENGINE_PORT` and `AMME_DASHBOARD_PORT`. The latest browser QA used ports 18091 and 13011 because other stacks already occupied default ports.

## Walkthrough

1. **Trading Overview:** show the current simulation state, ledger totals and exact public-reference attribution. Select the exogenous reference to compare the separate valuation channel.
2. **Market Terminal:** inspect order-book depth, current quotes, trades and execution lifecycle.
3. **Strategy Laboratory:** point out the selected `PHASE3_PROMOTED_ADAPTIVE_V2` preset, then explain that custom settings are separate. Directional spread and adverse sizing can be independently enabled while the risk gate remains active.
4. **Market Intelligence:** distinguish heuristic toxicity and economic markouts from calibrated probabilities; censored labels are not treated as matured outcomes.
5. **Risk & Exposure:** inspect reservations, limits and circuit breaker state.
6. **Performance Analytics:** compare public and exogenous execution contribution. Explain that Phase III is a relative promotion while absolute exogenous P&L is negative, and TRENDING drives more than 70% of positive paired advantage.
7. **Execution Audit & Replay:** step through recorded state and export actual JSON.

Do not describe synthetic returns as live trading results, claim real-market readiness, or run the consumed final-seed experiment again. The official tournament adapter protocol is unavailable.
