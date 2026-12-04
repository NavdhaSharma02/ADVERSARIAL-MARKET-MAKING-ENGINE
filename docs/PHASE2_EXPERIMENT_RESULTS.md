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

The [attribution summary](../results/phase2/attribution-summary.json) has per-regime results, execution edge, funded carry, active carry, fees and excess. [Raw rows](../results/phase2/existing-strategy-benchmark.json) include latency, markouts, risk and each channel. At that foundation checkpoint candidate training and evaluation had not run. The continuation validation and confidence intervals are recorded below. The final split remains unused.

## Corrected continuation validation

At simulation source checkpoint `4ad0924`, the corrected validation matrix contains 540 runs for each policy across 30 validation seeds, nine regimes and two market models. Both attribution channels and exogenous path fingerprints passed the driver's checks. Average exogenous P&L was −50.67 currency units for `ADAPTIVE_CONTROL`, 2.11 for `ADAPTIVE_V2` and −10.14 for `ADAPTIVE_SIDE_AWARE`. Mean paired advantages were 52.78 and 40.53 units respectively. Their seed-block bootstrap 95% intervals were [48.84, 56.67] and [35.43, 45.83].

The promotion gate also requires the public-reference net execution contribution to stay within 0.05 units of control. Its mean was 15.52 units for control, 8.36 for `ADAPTIVE_V2` and 8.76 for `ADAPTIVE_SIDE_AWARE`. Both candidates failed that predeclared floor. The recorded Phase II decision is `RETAIN_CONTROL`; the Phase II run itself did not access final seeds 30001–30100. After that decision, a separate owner-authorized Phase III protocol used the same numeric range once with new criteria and provenance. These Phase II results are synthetic, not evidence of real-market profitability. Phase II machine-readable rows and its exact gate decision are in `results/phase2/continuation/validation`; Phase III evidence is separately under `results/phase3/`.

## Feature ablations

The completed ablation matrix has 1,440 training-seed runs and includes positive and negative persistent-trend environments. With default candidate parameters, mean exogenous P&L for `ADAPTIVE_V2` was −164.81 units versus −228.09 when directional defense and toxicity sizing were disabled. `ADAPTIVE_SIDE_AWARE` averaged −132.83 versus −311.14 with its empirical estimator disabled. These are descriptive, within-model development comparisons across 120 runs per setting. The raw paired outcomes, scenario composition and parameter manifests must be examined before drawing broader conclusions.

## Expanded defensive and latency experiments

The 1,560-run development ablation includes 120 runs per setting over ten training seeds. Candidate A mean exogenous P&L was −164.81 currency units with directional defense, −185.97 with the symmetric flow-magnitude variant and −228.09 with the defense and sizing disabled. These are synthetic development comparisons and do not change the predeclared validation outcome. A separate 360-run stress-seed study varies competing-maker placement and cancellation delays at 0, 2 and 10 steps across both market models and the three policies. Raw rows and per-cell means are in `results/phase2/completion/competitor-latency`.

The estimator diagnostic groups predictions recorded before outcomes by predicted-cost bucket. Across 30 validation seed blocks, the 4+ cent bucket contained 20,845 matured fills and had mean seed selection −10.31 cents with a bootstrap 95% interval of [−10.79, −9.85]. The [2,4) bucket contained 41,088 fills and averaged −1.12 cents [−1.22, −1.02]. The zero bucket includes warm-up observations. Bucket membership, exposure and market regimes differ, so these descriptive results do not establish causal or real-market predictive performance. See `results/phase2/completion/estimator-diagnostics.json`.

The current default engine replayed all 1,620 saved validation runs with identical summaries after excluding added default option fields. The recorded retain-control decision therefore remains based on the original validation evidence. No final-seed run was performed.

The complete 1,620-run validation matrix was replayed on the source that adds explicit quote-side reasons. After normalizing the new default configuration and instrumentation fields, all summaries matched the original records. The gate decision remains unchanged.
