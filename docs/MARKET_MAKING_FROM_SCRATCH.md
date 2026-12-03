# Market making from scratch

This is a first-principles guide for a computer science student. All prices below are **integer cents per one unit**, quantities are whole units, and examples are hypothetical. They explain a proposed model; they do not describe verified application behavior. The accompanying [research audit](RESEARCH.md) records the sources and limitations, and [financial mathematics](FINANCIAL_MATHEMATICS.md) defines equations and accounting precisely.

## Start with an exchange, not a price chart

Imagine a program that holds two sorted maps. Buyers submit a maximum price they will pay; sellers submit a minimum price they will accept. Orders that cannot immediately trade wait in queues.

| Side | Price, cents | Queue, oldest first |
|---|---:|---|
| Sell | 10003 | seller C: 5 units |
| Sell | 10002 | seller A: 3, seller B: 7 |
| Buy | 9998 | buyer D: 6, buyer E: 4 |
| Buy | 9997 | buyer F: 8 |

The best bid is 9998; the best ask is 10002. The spread is 4 cents and the midpoint is 10000 cents, or $100.00. The midpoint is a convenient valuation reference, not a price at which you are guaranteed to trade.

Choose price-time priority for this teaching venue: the cheapest seller or highest-paying buyer trades first, then the oldest order at that price. An incoming buy limit order for 5 units at 10002 buys 3 from A and 2 from B, at the resting price 10002. B has 5 left. A buy limit of 10001 cannot trade and waits. An immediate-or-cancel order would cancel its unfilled remainder. A cancellation removes an existing order; it does not undo completed trades. A price modification needs a documented priority rule, usually modeled here as cancel plus a fresh order.

This example defines a simulator convention. The assessment did not provide actual matching rules. A queue is important: placing a bid at 9998 behind ten units does not mean the next one-unit sell fills your quote. A simulator that awards every touching quote a fill creates imaginary revenue. Displayed top-of-book data alone also cannot tell you every hidden order or your exact queue position.

## What a market maker does

A market maker offers to buy and to sell, hoping to earn compensation for providing immediacy while managing the assets it accumulates. Posting an order is not earning money. You need a counterparty, a valid match, and a ledger transition.

Suppose your bid buys one unit at 9998 and later your ask sells it at 10002. Gross trading gain is 4 cents. If each fill costs 1 cent, the round trip nets 2 cents. If instead the midpoint falls to 9990 after your purchase, the marked value of that inventory is down 8 cents before fees. The displayed spread is small compared with even a modest move against you.

Spread capture is therefore conditional on **which orders choose to trade with you**. A trader who knows the price is about to rise is happy to buy your cheap ask. A trader who knows it is about to fall sells to your expensive bid. You may appear to be collecting spreads while transferring value to better-informed counterparties. That is adverse selection.

Fast code helps only if it reduces a relevant exposure, such as how long stale quotes remain executable. Fast processing of a bad quote can still lose money.

## Follow one exact ledger

Use a long-only model for a first implementation: inventory cannot fall below zero, cash cannot be borrowed, and outstanding orders reserve resources. This is a design choice, not an AS assumption or a tournament rule.

Begin with 100000 cents cash and 2 units of inventory. Marked at midpoint 10000, initial equity is `100000 + 2 × 10000 = 120000` cents. Assume a fee of 1 cent **per unit per fill** in this example.

| Transition | Cash, cents | Inventory | Equity at the stated midpoint |
|---|---:|---:|---:|
| Initial, midpoint 10000 | 100000 | 2 | 120000 |
| Buy 1 at 9998, pay fee 1 | 90001 | 3 | 120001 at midpoint 10000 |
| Sell 1 at 10002, pay fee 1 | 100002 | 2 | 120002 at midpoint 10000 |
| Midpoint subsequently falls to 9990 | 100002 | 2 | 119982 |

The completed round trip made 2 cents, but total equity is now 18 cents below its initial value because the two original units lost 20 cents. Both statements can be true. Report total equity P&L separately from any fill-pair accounting. Counting sale proceeds as profit is wrong; principal paid to acquire the asset must be accounted for.

If you finish with inventory, marking it to midpoint does not put cash into the account. Selling the remaining 2 units at an actual bid of 9988 with 1-cent/unit fees produces cash `100002 + 2 × 9988 − 2 = 119976`. Relative to initial marked equity, net result is −24 cents. The difference from midpoint equity is the cost of crossing the spread and paying liquidation fees. Thin depth may force worse prices; do not assume unlimited liquidation at the best bid.

A buy order for 3 units at 9998 should reserve enough cash for its worst permitted cost, including fees. With only 2 units owned, two separate sell orders of 2 units each are not both safe: reserve across all outstanding asks. On partial fill, debit/credit executed quantity and release only the correct remainder of the reservation. A requested cancellation does not release resources until the modeled venue confirms it.

## Inventory changes the quote you want

If your desired inventory is 2 units and you own 3, you may prefer selling over buying. Lowering both quotes makes the ask more competitive and the bid less attractive. With too little inventory, the reverse tilt encourages replenishment.

AS gives a principled reference for this idea under restrictive stochastic assumptions. It shifts a reservation price away from the midpoint in proportion to signed inventory, volatility variance, and remaining horizon. Its approximate spread adds compensation for inventory risk to a term reflecting how rapidly execution opportunities disappear as quotes move away.[1]

For a long-only agent, “neutral” need not mean holding zero units. One possible heuristic uses deviation from a target (`inventory − target`) to tilt quotes, but that substitution changes the original model. Hard inventory/cash guards remain necessary even when the formula tilts in the right direction. A mathematical preference for fewer purchases does not prevent an extra purchase from violating a resource constraint.

Near the inventory cap, suppress or shrink bids. At zero available inventory, suppress asks. In a stressed market, doing nothing may be the correct risk action. A kill switch should cancel outstanding quotes through the same modeled lifecycle; it cannot retroactively remove fills already in flight.

## Use observable information carefully

Return to best bid 9998 and ask 10002. Suppose bid depth is 30 and ask depth is 10. Define bid fraction `I = 30 / 40 = 0.75`. A queue-weighted midpoint is

`w = 0.75 × 10002 + 0.25 × 9998 = 10001` cents.

It leans upward because the ask queue is thinner relative to the bid queue. It is an inexpensive signal candidate, not a fact about tomorrow’s price. Spoofed, stale, or suddenly cancelled depth can make it misleading. If both sides have zero size, do not divide by zero or silently invent a valid book.

Stoikov’s fitted micro-price uses conditional future-midpoint adjustments and estimated book-state transitions; his slides distinguish it from this weighted midpoint.[3] Calling the simple formula a proxy keeps the distinction visible. A fitted model needs calibration data, held-out checks, and a fallback for unseen states.

Order-flow imbalance asks a different question: **what changed?** At unchanged best quotes, bid size rising from 30 to 35 contributes +5 units; ask size dropping from 10 to 7 contributes +3. Together OFI is +8. This includes cancellations, not merely trades. Best-price changes require the full event formula in the mathematics document; naive subtraction across different prices is incorrect. The original OFI paper supports a contemporaneous empirical impact relation, not a guaranteed future trading edge.[2]

A signed trade imbalance such as `(buyVolume − sellVolume) / totalVolume` is a different feature. Give it its own name. All signal updates must be causal: the decision at event n can use observed events through n, never a later price hidden in the simulator state.

## Measure whether your fills are harmful

Let `side = +1` when you buy and `−1` when you sell. A useful markout at horizon h is

`side × (future midpoint − fill price)`.

You buy at 9998; five events later midpoint is 9990. Gross markout is −8 cents/unit. You sell at 10002; five events later midpoint is 10010. Gross markout is also −8. In both cases your counterparty traded favorably relative to the later midpoint.

But a fill at the bid initially has positive markout relative to the current midpoint even when the future midpoint does not move. To separate spread capture from selection, also track `side × (future midpoint − decision midpoint)`. State the horizon in events or seconds, and show whether fees are included. Average over matured fills only, report sample counts, and keep buy/sell results separately before pooling.

You cannot know the five-event markout at the instant of a fill. Maintain a queue of pending observations and mature each only when its horizon arrives. Feeding future markouts directly into current quote decisions is lookahead leakage. Simulator-only labels such as “this trader is informed” can evaluate diagnostics, but they should not be available to the strategy unless the rules explicitly allow them.

A toxicity heuristic might combine recent negative matured markouts, high volatility, or persistent one-sided flow to widen quotes or pause a side. That score is a designed control, not an estimated probability of informed trading. The VPIN dispute illustrates why prediction must be compared with simple volume/volatility controls and why trade-classification choices matter.[5]

## Adapt without confusing estimation and accounting

An exponentially weighted moving average (EWMA) keeps a cheap estimate that gives greater weight to recent observations. If previous variance is 4 cents²/step, the newest midpoint change is 4 cents, and update weight is 0.1, new variance estimate is `0.9 × 4 + 0.1 × 16 = 5.2`. Estimated volatility is `sqrt(5.2) ≈ 2.280` cents/√step.

This is a zero-drift squared-change estimator, not a universal unbiased volatility estimate. Trends, irregular event spacing, and microstructure effects complicate interpretation. Keep the unit consistent: a per-event estimate is not automatically per-second volatility.

A regime controller can compare a fast volatility estimate with a slower one, require persistence before entering stress, and use a different exit threshold to prevent constant switching. If thresholds are tuned until one demonstration run looks attractive, apparent intelligence may just be overfitting. Freeze parameters and evaluate additional seeds and mechanisms.

Use floating point for these approximate estimates; settled cash and order quantities need exact integer arithmetic. Convert quotes to the tick grid once, with bids rounded downward and asks upward. Validate nonnegative prices, spread, resource reservations, maximum sizes and finite estimator values after conversion. Checked arithmetic must reject overflow rather than wrap money into negative balances.

## Build an experiment that can contradict the strategy

A deterministic event loop processes a total order such as `(logical time, sequence number)`. Given identical initial state and an identical ordered input trace, it should reproduce fills, balances, risk decisions and reports. Wall-clock timing, unordered iteration and concurrent mutation should not affect economics. Fixed RNG seed is helpful, but preserve algorithm/version/configuration and input events too.

Use at least three comparison agents: no-trade, fixed-spread with the same limits, and inventory-aware without extra predictors. Then remove one adaptive feature at a time. Run unseen seeds under random flow, drift, jumps, stale-quote snipers, cancellation bursts and thin books. Positive P&L only against random traders does not demonstrate resistance to adverse selection.

Report net P&L after liquidation/fees, drawdown, inventory, fills, quote uptime and markouts. Show distributions and losses, not just the best run. A risk controller that never trades may avoid losses but fails to demonstrate useful market making; pair safety metrics with participation and economic metrics.

Keep computation speed separate. A JMH quote calculation benchmark should consume its result, warm up the JVM and use multiple forks; the official dead-code example shows why an unused calculation can appear unrealistically fast.[28][29] A complete simulation benchmark also includes event generation, matching, accounting and reporting. HTTP/UI latency belongs to another measurement scope. No such benchmark has been run for this tutorial.

## Questions to answer at a technical defense

- What exactly makes an order fill, and where is queue position represented?
- Which inputs can the agent observe at the instant of a quote decision?
- What changes cash, inventory and reservations during a partial fill or delayed cancel?
- Is the quoted formula AS, an approximation, or a custom heuristic, and what are its units?
- Does your “micro-price” fit transition probabilities or just weight the best quotes?
- Which adversary makes the strategy lose, and what does the risk controller do then?
- Which results came from held-out seeds, and what costs and liquidation assumptions were included?
- Which measurements are actual executable evidence, and which are proposed experiments?

## Implementation crosscheck

The integration owner must map these examples to actual matcher, ledger, estimator, strategy and risk symbols and executed tests. Until then, treat this document as a teaching reference. In particular, verify whether the code permits shorts, whether it uses per-fill or per-unit fees, whether cancels are immediate, and whether “OFI” is event-based or a different proxy. Do not infer these choices from the prose.

## Sources

[1] https://math.nyu.edu/inmemoriam/avellaneda/HighFrequencyTrading.pdf — AS2008, equations 1, 12, 25–26
[2] https://arxiv.org/pdf/1011.6402 — Cont–Kukanov–Stoikov OFI paper, arXiv v3
[3] https://wwwf.imperial.ac.uk/~ajacquie/Gatheral60/Slides/Gatheral60%20-%20Stoikov.pdf — Stoikov author slides: micro-price framework
[5] https://pure.au.dk/ws/portalfiles/portal/83819068/rp13_42.pdf — Andersen–Bondarenko: Reflecting on the VPIN Dispute
[28] https://github.com/openjdk/jmh/blob/a194eead0136bb66e5e59e4fdb2e18543e730929/README.md — jmh: README.md
[29] https://github.com/openjdk/jmh/blob/a194eead0136bb66e5e59e4fdb2e18543e730929/jmh-samples/src/main/java/org/openjdk/jmh/samples/JMHSample_08_DeadCode.java — jmh: jmh-samples/src/main/java/org/openjdk/jmh/samples/JMHSample_08_DeadCode.java
