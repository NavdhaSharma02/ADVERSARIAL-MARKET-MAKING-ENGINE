# Phase II existing-strategy results

All 279 scenario rows and six scale rows reconcile at zero doubled cents on both channels. Each of the 45 paired seed and regime groups shares its exogenous terminal reference across all five strategies. Values below are major currency units and include modeled fees.

| Strategy | Runs | Mean public net P&L | Mean exogenous excess vs funded hold |
|---|---:|---:|---:|---:|
| ADAPTIVE | 45 | +45.71 | -55.32 |
| AVELLANEDA | 45 | +10.95 | -89.93 |
| FIXED | 45 | +9.52 | -91.45 |
| INVENTORY | 45 | +6.90 | -94.11 |
| VOLATILITY | 45 | +12.12 | -88.87 |

The corrected ADAPTIVE policy remains below funded hold on average on the exogenous reference. The informed-label classifier recorded zero true positives and 9,123 false negatives on its 45 primary rows. The same counts occur in the Phase I primary adaptive rows. This says nothing about a future economic-outcome detector.

The [attribution summary](../results/phase2/attribution-summary.json) has per-regime results, execution edge, funded carry, active carry, fees and excess. [Raw rows](../results/phase2/existing-strategy-benchmark.json) include latency, markouts, risk and each channel. Candidate confidence intervals, training, validation and final evaluation are NOT_RUN.
