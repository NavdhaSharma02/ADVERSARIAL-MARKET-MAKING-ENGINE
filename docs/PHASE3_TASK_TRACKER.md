# Phase III experiment tracker

This file records the completed Phase III quantitative experiment. Current final-release corrections and package tasks are tracked separately in [`RELEASE_CLOSURE_TRACKER.md`](RELEASE_CLOSURE_TRACKER.md); do not use the older checkpoint statuses or hashes from previous revisions as the current release status.

## Experimental tasks

| Task | Status | Evidence | Source | Limitation |
|---|---|---|---|---|
| II-04A correctness closure | PASS | Phase II continuation tests and `INVARIANTS.md` | Phase II foundation revision | The modeled settlement/exchange contract is local synthetic behavior. |
| II-05–II-11 competitive implementation | PASS | Candidate, estimator, persistent liquidity, queue retention, public feature boundary and experiment tests | Phase II continuation revision | Strategies remain stylized; no real-market calibration. |
| II-12 screening/training | PASS | Frozen plans, training results and configuration manifest | Phase II training revisions | Training is development evidence only. |
| II-13 validation | PASS | `results/phase3/validation/selection-decision.json`, raw rows, paired seed analysis | Source `6489405…` | ADAPTIVE_V2 qualified under Phase III's predeclared relative gates. |
| II-14 held-out evaluation | PASS (one-shot) | `results/phase3/final/decision.json`, raw rows, one-shot marker | Source `9539696…` | Final seeds consumed once. ADAPTIVE_V2 selected relative to control; absolute profitability not established. |
| II-15 systems experiments | PASS | Phase II arrival intensity/duration records; see `SCALABILITY.md` | Recorded simulator revisions | Synthetic workload and shared-host observations. |
| II-16 dashboard | PASS | Seven connected views, REST/SSE, current browser report/screenshots | Corrected app revision | No manual screen-reader or visual baseline comparison. |
| II-17 documentation | PASS | Learning, architecture, math, strategy, audit and submission docs | Current docs plus checkpoint labels | Personal mastery remains owner work. |
| II-18 verification | PASS | Historical experiment verification plus current `RELEASE_CLOSURE_VERIFICATION.md` | Per-command source revisions recorded separately | Independent audit ZIP was unavailable. |
| II-19 evidence archives | PASS for final local R2 packages | Complete and compact archives plus payload checksums and Git history bundle are verified; current evidence is indexed in `AMME-Final-Archive-Verification-R2.json` | Final local correction commit (see external archive metadata) | No public hosting/publishing is claimed.

## Research decisions

The historical Phase II decision remains `RETAIN_CONTROL`. The prospective Phase III protocol was frozen before validation and selected ADAPTIVE_V2 for one held-out evaluation. Its absolute mean exogenous P&L remains negative; more than 70% of the positive paired improvement came from TRENDING. No further parameter search or final-seed rerun is authorized. The correct application default and current release evidence are in `RELEASE_CLOSURE_TRACKER.md`.
