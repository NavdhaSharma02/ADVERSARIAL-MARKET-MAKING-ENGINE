# Phase II strategy comparison

This document summarizes the completed Phase II continuation, while preserving the older foundation checkpoint in Git history. The tested source release is R3, `c51cb9e0e3d35ea368f568b53a88559a9b7c79ae`; simulation runs were produced from `4ad092446c52366d32926389a7c2441a603e77c5`. Raw paired rows and the decision are indexed by [Phase III evidence index](PHASE3_EVIDENCE_INDEX.md).

## Validation result

The Phase II validation used the predeclared scenarios and seeds and kept the final range `30001–30100` reserved. The selected default remains **ADAPTIVE_CONTROL**. Both experimental candidates passed the recorded portfolio, inventory, tail-loss, drawdown, determinism and invariant checks, but failed the frozen **absolute public-reference net execution-contribution floor**. No candidate was promoted.

| Validation metric | ADAPTIVE_CONTROL | ADAPTIVE_V2 | ADAPTIVE_SIDE_AWARE |
|---|---:|---:|---:|
| Mean exogenous net P&L / run | -50.67 | +2.11 | -10.14 |
| Public-reference net execution contribution / run | 15.52 | 8.36 | 8.76 |
| Exogenous-reference net execution contribution / run | -13.08 | -6.05 | -5.45 |
| Mean absolute active inventory | 10.79 | 4.61 | 7.30 |
| Worst-decile average P&L / run | -815.60 | -542.28 | -658.88 |
| Filled units | 390,092 | 176,998 | 256,808 |

P&L columns are currency units; the underlying ledgers and attribution rows use integer cents. “Execution contribution” is measured relative to a stated reference and is not total portfolio P&L. The exogenous price is a synthetic paired research reference, not known real-market fair value. Candidate strategies reduced active inventory and improved some portfolio diagnostics, but the held promotion rule also required absolute public execution income. A lower-volume strategy could not satisfy that separate total-income floor even when its per-unit execution quality looked better. That is a limitation of the historical gate design, documented without changing the Phase II decision after results.

The paired improvement was highly concentrated in TRENDING (about 87.8% of the aggregate ADAPTIVE-versus-FIXED advantage in the corrected diagnostic). Do not generalize that result to non-trending markets. Across existing policies, net execution contribution under the exogenous reference remained negative. The independent review replayed all 1,620 validation configurations and found no differences in financial outputs, traded volumes, drawdowns or complete exogenous-path fingerprints; its audit scope and limitations remain in the R3 archive.

## Historical comparators and scope

FIXED, INVENTORY, VOLATILITY, AVELLANEDA and ADAPTIVE remain available. ADAPTIVE_CONTROL preserves the legacy adaptive formula for candidate comparison. The Phase II candidates are selectable and were trained and evaluated under the frozen Phase II protocol. `ADAPTIVE_FIXED` is a separately requested Phase III diagnostic, not part of the historical Phase II decision and has not been evaluated here.

The official Phase II outcome is **RETAIN_CONTROL**. Its final evaluation did not use the reserved range. **After Phase II was frozen**, the owner separately authorized a prospective Phase III protocol; that distinct experiment used seeds 30001–30100 once and recorded `PROMOTE` for ADAPTIVE_V2 relative to control. This does not rewrite the Phase II decision or meet a claim of absolute profitability. See [Phase III strategy results](PHASE3_VERIFICATION.md), [task tracker](PHASE2_TASK_TRACKER.md), [verification](PHASE2_VERIFICATION.md), and the evidence index for provenance.
