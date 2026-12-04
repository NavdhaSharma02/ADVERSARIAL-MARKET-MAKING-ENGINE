# Phase II defect register

Reviewed revision `8f7d346fd915c533cc655433154b357b43a99009`.

| Finding | Reproduction and correction | Disposition |
|---|---|---|
| F-01 execution reference timing | Phase I Simulator.consume read mutable mid after submit had already changed the book. It could reflect an earlier unrelated observation. The submit wrapper now records a reference before touching the book and passes it to the fill consumer. The half-cent multi-fill analytics fixture checks markout units. | FIXED_AND_VERIFIED — ArrivalAndReferenceTest covers multiple fills with the designated pre-match reference |
| F-02 mixed observation times | Phase I observedMarket read current touch after pending deliveries while retaining old mid and imbalance. measureBook now refreshes after due deliveries. SimulatorTest checks published observation coherence and sequence. | FIXED_AND_VERIFIED — ArrivalAndReferenceTest covers delayed delivery and coherent observation |
| F-03 sizing overwrite | Strategies reduces quantity for inventory distance greater than 100, then the toxicity branch recomputes it from baseSize. At base 5, inventory 160, toxicity 0, the second assignment overrides 2 with 5. | CONFIRMED; preserved in historical control and avoided by multiplicative sizing in Candidate A |
| F-04 position notional | RiskManagerTest marks 10 units at 100 then 110. The 1,000-cent cap rejects a buy at the second mark while permitting a funded sell. | DESIGN_LIMITATION; admission restriction, not a continuous mark bound |
| F-05 settlement ordering | Existing duplicate, conflicting ID and reservation tests pass. The ledger computes next balances before committing. | NOT_REPRODUCED as a corruption defect in the supported local path |
| F-06 expiry amendment | Both new tests fail against the baseline revision and pass against corrected source. Invalid replacement expiry no longer cancels the original, and an expired original cannot be amended. | FIXED_AND_VERIFIED |
| F-07 fill metrics | Phase I divided execution records by attempts. Added executionRecordsPerOrderAttempt and kept fillRatio as an alias. Quantity fillRate retains its original denominator. | FIXED_AND_VERIFIED |
| F-08 one-sided stale mark | ReferencePrice now retains last valid mark and its age and provenance. One-sided books cannot initiate new quote decisions. | FIXED_AND_VERIFIED |

## Continuation findings

- **Corrected — due acknowledgement ordering.** The earlier experimental scheduler could process random opposing flow before orders already due at a step. This affected pilot and screening interpretation. Those rows are preserved under `superseded-scheduler`, and the corrected scheduler is used for the new experiment plan. The core regression run passed after the change.
- **Corrected — dashboard TypeScript target.** Bigint literal syntax failed the existing TypeScript target. The exact-money component now uses `BigInt(...)`, and typecheck and production build passed.
- **Open verification — experimental promotion.** Validation retained the control because both candidates failed the public execution-contribution floor. Final seeds remain unused.
