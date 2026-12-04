# ADR 007 — Separate the sample evaluation from the full test suite

## Context and problem

The assessment requires an end-to-end sample command under three minutes. On a heavily loaded shared host, an empty-cache run that also executed the complete test suite took 181 seconds.

## Alternatives

Run the complete suite inside every sample invocation, or compile production classes and perform invariant verification in the simulation while retaining a separate full-test command.

## Decision

`make run` compiles production classes, executes the deterministic sample twice, verifies the book, ledger, both attribution channels and risk state during processing, compares replay and writes actual JSON. `make test` executes the full unit, property and API suite. The revised empty-Maven-cache run took 78.03 seconds and the warm run 22.84 seconds, with Java 21 preinstalled and shared-host contention.

## Consequences and revisit conditions

The sample does not replace the full regression suite. It downloads build dependencies on a genuinely empty cache and the time depends on network and host load. Revisit the workflow if assessment instructions require a particular test command or if a clean environment exceeds the deadline. Preserve the slower predecessor result as evidence.
