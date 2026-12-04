# Adversarial defense

> Phase II continuation: see [continuation guide](PHASE2_CONTINUATION.md), [task tracker](PHASE2_TASK_TRACKER.md) and [verification](PHASE2_VERIFICATION.md) for newer implementation and evidence. Earlier measurements below retain their original scope.

Adverse selection means trading with someone whose information makes our quoted price unfavorable. Toxic flow is an economic description, not proof of intent. A large price jump alone is insufficient to identify an adversary. The strategy must infer public symptoms, while the simulator may retain labels for evaluation.

`ToxicityMonitor` observes actual executions (aggressor side and quantity) and completed-step public mid/depth. Signed flow is an EWMA of `(buyVolume−sellVolume)/(buyVolume+sellVolume)`. Other features measure normalized momentum, depth depletion and arrivals relative to an online baseline. The score is a bounded weighted heuristic with stronger weight when price movement agrees with flow. `Evidence` exposes each component. `AnalyticsTest` verifies that a jump with no directional trading has zero toxicity and that all scores remain bounded. This is neither canonical Cont OFI (which tracks quote changes) nor VPIN nor a calibrated malicious-trader probability. Dashboard depth imbalance is labeled separately from signed trade flow.

Adaptive defense widens quotes and reduces size, with inventory skew and bounded momentum; accepted stale quotes remain live until latency expires. Public arrival-time post-only checks reject crossings. Risk halts cancel accepted exposure independently of defense flags. `DEFENSE` audit events explain threshold crossings. The implementation does not claim optimal one-sided withdrawal or an independently calibrated classifier.

The environment includes random noise, public momentum, contrarian/mean-reversion, informed latent-current-fair exploitation, sweeping bursts, a dynamic finite two-sided competing maker, and a regime switcher, plus spoof/cancel and quote-stuffing patterns. Every actual execution uses the same FIFO book. Labels never enter PublicMarket. Opponent controls choose an individual policy or the regime schedule; explicit mixture maps are supported by API/CLI construction. No live manipulation or real-money exchange is involved.

Offline confusion counts classify INFORMED steps as positive and other synthetic policies as negative at score≥.55 after the step. This narrow label does not equate every other policy with benign economics, and the post-step diagnostic is not an advance-prediction result. Precision is null if no predicted positives; recall is null if no true positives are possible. False positives can reduce spread capture through unnecessary widening; false negatives leave stale quotes exposed. Economic ablations are more meaningful than accuracy alone.

`MarkoutTracker` measures10-step quantity-weighted gross/net fill markouts and selection components. Buy sign is+1, sell−1. Fees are per-execution and subtracted per unit only for diagnostics. Future marks mature offline and never influence prior decisions; pending end-of-run fills are censored. Recent matured records feed the dashboard, aggregate totals feed benchmark summaries. A buy9998 with later mid9990 gives−8 gross and−9 net with1 cent/unit fee; this independent example is a regression test.

Limitations: depth refresh is stylized, score weights are heuristics, hidden liquidity/venue fragmentation and irregular real-time sampling are absent. Report actual detection counts, economic losses, individual-opponent comparisons and component ablations from results/benchmark.json. Do not infer live adversarial detection quality from synthetic labels.

## Phase II foundation

Phase I and corrected existing-policy ADAPTIVE each recorded zero true positives and 9,123 false negatives in the 45 primary rows. The score remains heuristic. The current ten-step markouts preserve half-cent pre-match references. Multi-horizon economic labeling is pending.

The completed development matrix compares directional, symmetric and disabled defense. The symmetric comparator applies the observed flow magnitude to both sides; its result is a synthetic ablation and is not an official tournament benchmark. The empirical estimator diagnostics group pre-outcome predictions by bucket and report seed-block intervals. The informed-label confusion matrix concerns the simulator’s offline label and does not establish detection of real manipulation.
