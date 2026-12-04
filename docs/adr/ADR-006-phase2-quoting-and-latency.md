# ADR 006 — Explicit quote reasons and competing-maker latency

## Context and problem

The research dashboard needs to explain omitted sides, and fairness experiments need separate competing-maker placement and cancellation delays. Financial decisions must remain deterministic and existing quote-intent callers must remain compatible.

## Alternatives

A strategy could return an expanded `QuoteIntent`, or the dashboard could infer the cause after a decision. The former changes the established four-field contract. The latter can misidentify the rule that actually omitted a side. For latency, immediate replacement is simple but cannot represent in-flight competitor intentions.

## Decision

Keep `QuoteIntent` intact and return a separate `QuoteDecision` from an optional strategy method. Candidates report their actual decision rules; legacy adapters retain a generic omission reason. Capture the IDs present at a competitor cancellation intention and apply only those IDs at the configured delivery step. Separate nullable latency options preserve historical defaults. Add numerical and event-timing regressions.

## Consequences and revisit conditions

The explanation allocates a small decision object at each decision. The delay queues retain pending intentions and explicit cancellation IDs. This is suitable for the bounded local simulator and single-writer event loop. Revisit allocation and queue bounds after measuring sustained traffic, and revisit exchange semantics when an official asynchronous tournament protocol is available. Candidate explanations describe strategy logic and do not replace independent risk admission.
