# ADR0004 — Causal observations and bounded streaming

Status: accepted after reproduced integration/audit failures.

Context: book reads originally decayed volatility twice per step, and gzip buffered small SSE events. Diagnostics and UI could therefore disagree with the intended observation clock even when matching/ledger were correct.

Alternatives: event-time variance with normalized timestamps; once-per-step variance; arbitrary update-on-read. Select once-per-completed-step midpoint variance with an explicit effective step horizon. Markouts mature offline after ten steps and never enter prior strategy decisions. Labels remain evaluation-only. Disadvantage: irregular physical-time markets need a different elapsed-time estimator.

For local UI choose compact sampled immutable histories, latest-state publication, max16 I/O consumers and no Next compression. Alternatives were per-route no-transform/explicit flush and a dedicated stream proxy. Disabling compression is simplest verified local correction, spending bandwidth rather than risking buffered startup. Historical observations are not a durable full audit store. Revisit per-route compression/proxy policy and bounded command admission before internet/multi-tenant deployment.

Evidence: fixed-mid regression sqrt(.94), censored markout regression, gzip-request first-event test within2s, concurrent API reads/controls and seven-view actual browser checks. This is measured/tested behavior, not a hard scheduling or network latency guarantee.
