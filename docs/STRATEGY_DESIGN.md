# Strategy design and calibration

> Phase II continuation: see [continuation guide](PHASE2_CONTINUATION.md), [task tracker](PHASE2_TASK_TRACKER.md) and [verification](PHASE2_VERIFICATION.md) for newer implementation and evidence. Earlier measurements below retain their original scope.

## Why a quote is a decision about risk
A market maker trades immediacy for spread, accepting inventory and information risk. Buying below a current midpoint is not automatically profitable: the next observable price may fall more than the spread earned. All five strategies receive the same public interface and independent risk gate. Their outcomes use the same seeded exogenous streams, although their actions can change realized tape and queue state.

FIXED uses the configured constant half-spread/base quantity. INVENTORY shifts center by−.12×(inventory−50) cents: above target it lowers both quotes to discourage buys and encourage sells. VOLATILITY widens half-spread to max(fixedHalfSpread,1.5sigma). AVELLANEDA uses reservation center `m−(q−50) gamma sigma² tau` and half-spread `.5 gamma sigma² tau + log1p(gamma/k)/gamma`. Gamma has inverse-cent units, k inverse-cent units, sigma cents/sqrt(step), and tau is an **effective .05..1 step horizon** obtained by clamping remainingSteps/1000. It is a bounded heuristic horizon, not the literal paper's entire remaining trading session. Limits/clamps/passivity mean no optimality theorem applies.

ADAPTIVE adds displayed-size weighted-touch displacement, bounded observed trend, toxicity/depth-imbalance widening and toxicity-dependent size reduction. It also budgets known per-unit fees, configured latency uncertainty `.2sigma sqrt(latencySteps)` and thin-touch depth. Large inventory deviation reduces base size. These public venue constraints are not hidden future inputs. The risk gate can reject any output. A fixed positive size/replacement interval is intentionally explainable; no LLM, RL policy or hardcoded seed decisions are involved.

Numerical AS example: m10000, q60, target50, sigma2, gamma.05, k.5, tau1 gives reservation9998 and half-spread .1+log(1.1)/.05≈2.0062 cents before buffers/clamps. Inventory compensation is2 cents. Units cancel to cents in both terms. log1p avoids subtractive precision loss; gamma/k is bounded by validated parameters. Bid floors and ask ceils outward to cents; final passivity checks use observed touch, then arrival checks use the newer touch. At arrival a formerly passive quote may be rejected.

## Calibration discipline
`EvaluationCli calibrate` searches gamma{.02,.05,.1}×k{.3,.5,.8} on training seeds11/12/13. Its predeclared objective is summed net P&L cents minus50,000×maximum-drawdown fraction. It reports the selected candidate and default on validation21/22/23 without changing the default configuration. Evaluation101..105 is disjoint; scale201..203 and warmup9000..9004 are separate. results/calibration.json records actual trials. There is no claim that this tiny grid estimates structural arrival intensity or finds globally optimal parameters. Volatility/liquidity are synthetic generator controls, not calibrated real-market estimates.

The benchmark preserves frozen default strategy parameters so comparison is reproducible and does not select the best evaluation seed. Component ablations independently remove inventory skew, volatility spread, toxicity defense or trend. The `defenseEnabled=false` bundle removes toxicity/trend contributions; known fees, latency, depth buffers and the independent risk gate remain active. Opponents are also tested individually and as a schedule. Negative results and buy-and-hold comparisons matter: initial50-unit inventory can earn trend P&L without market-making skill.

`StrategiesTest` checks independently computed quotes, public weighted-touch direction and parameter bounds. `SimulatorTest`/properties check execution/accounting invariants across conditions. Financial results are evidence within the stylized model, not proof of out-of-sample real-world alpha. Read BENCHMARKS.md for actual means, dispersion, losing regimes and costs.

## Phase II foundation

Legacy ADAPTIVE can overwrite its inventory size reduction when toxicity sizing recomputes quantity from base size. Phase II deliberately retains this formula for the existing-policy diagnostic. See PHASE2_STRATEGY_COMPARISON.

## Experimental candidates

`AdaptiveV2Strategy` uses independently controlled directional spread and size responses to public signed aggressive flow. Inventory and toxicity sizing factors multiply, so one reduction cannot overwrite the other. `AdaptiveSideAwareStrategy` uses causally matured eligible fill outcomes to estimate side-specific adverse cost. Both return `QuoteIntent` and are experimental until promotion gates pass. The historical adaptive formula is retained as `ADAPTIVE_CONTROL` for paired comparisons. Parameter and seed manifests accompany the raw experiment outputs.

The optional symmetric ablation uses `toxicity × abs(signedFlow)` as risk on each side. It applies the same spread and sizing rules to both sides. This is a controlled comparison for the directional heuristic and is disabled by default.

Candidate decisions now retain explicit per-side reasons. A valid quote is `QUOTED`; omissions identify invalid or stale reference, unavailable inventory, zero size after lot rounding, invalid price, excessive protective spread, non-finite input or a crossed proposal. Legacy adapters report a generic strategy omission when a side is absent. These explanations describe the decision and do not authorize an order, which still requires the risk gate.

## Final Phase III selection update

The distinct Phase III frozen experiment selected ADAPTIVE_V2 relative to ADAPTIVE_CONTROL; it does not change Phase II's RETAIN_CONTROL result. On held-out synthetic scenarios the paired exogenous improvement was +9,147.19 cents/run (95% CI +9,034.00 to +9,263.06), but V2's absolute mean exogenous P&L was −4,870.72 cents/run. This is not absolute profitability. ADAPTIVE_FIXED is retained as the corrected-sizing control diagnostic. TRENDING accounts for >70% of positive paired advantage, so broad generalization is restricted. See `results/phase3/final/decision.json` and the evidence index.
