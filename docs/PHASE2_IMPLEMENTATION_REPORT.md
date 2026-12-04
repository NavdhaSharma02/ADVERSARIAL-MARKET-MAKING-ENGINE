# Phase II implementation checkpoint

> This section records the foundation checkpoint. For the continuation and validation decision, see [Phase II continuation](PHASE2_CONTINUATION.md) and [verification](PHASE2_VERIFICATION.md).

Source checkpoint `6337feb4e57677853a61f947ae1726d632028ca4`.

- **II-00** recorded the baseline, original checksums, dependency and test inventory, and fresh baseline sample. Java tests, Node tests, type check, production build and submission checker passed.
- **II-01** reproduced both expiry defects against Phase I. Source evidence and limitations for all eight findings are in PHASE2_DEFECT_REGISTER. Phase I sizing behavior was preserved.
- **II-02** introduced MarketObservation and ReferencePrice. Simulator.submit captures one pre-match reference for every execution in the operation. Quote decisions refresh touch and depth together after due deliveries. Public mid metadata preserves exact half cents and marks carried references invalid for new quotes. Existing strategies and ledger retain their whole-cent inputs. EWMA still updates once per simulation step.
- **II-03** added expiry checks before amendment mutates the original, exercised a mark-driven exposure breach and kept the fill metric alias. Existing exact execution deduplication and settlement code remain in use.
- **II-04** added one attribution implementation, instantiated for public and offline exogenous references. Each checks settled cash, inventory and exact identity after each step. Changed files and verification commands are indexed in task-status.json. The finance examples and 200 generated partial round trips passed.
- **II-05–II-14** remain open. No candidate results, freeze or promotion were produced.
- **II-15–II-19** are limited to measurements, documentation, verification and packages for the delivered foundation. No arrival-intensity test or new dashboard feature is claimed.
