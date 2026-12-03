package com.marketmaker.simulation;
import com.marketmaker.accounting.Ledger;
import com.marketmaker.adapter.ExchangeAdapter;
import com.marketmaker.adversarial.OpponentConfig;
import com.marketmaker.adversarial.OpponentModel;
import com.marketmaker.analytics.OnlineStatistics;
import com.marketmaker.domain.*;
import com.marketmaker.events.EventJournal;
import com.marketmaker.execution.FillProcessor;
import com.marketmaker.matching.MatchingEngine;
import com.marketmaker.orderbook.OrderBook;
import com.marketmaker.risk.RiskManager;
import com.marketmaker.strategy.*;
import java.util.*;
/** Deterministic single-writer discrete event simulator. All actual fills come from OrderBook. */
public final class Simulator {
  private static final String OURS = "MM", EXTERNAL = "LP";
  private static final long START_PRICE = 10000;
  private record Pending(int due, long observed, Quote quote) {}
  private final SimulationConfig config;
  private final OpponentConfig opponents;
  private final StrategyOptions strategyOptions;
  private final StrategyParameters parameters;
  private final SplittableRandom priceRandom, flowRandom, liquidityRandom;
  private final ExchangeAdapter book = new MatchingEngine();
  private final Ledger ledger = new Ledger(1_000_000, 50, START_PRICE);
  private final RiskManager risk;
  private final FillProcessor fillProcessor;
  private final MarketMakingStrategy strategy;
  private final Deque<Pending> pending = new ArrayDeque<>();
  private final Deque<TradeView> trades = new ArrayDeque<>();
  private final EventJournal events = new EventJournal(100);
  private final List<Snapshot> history = new ArrayList<>();
  private final OnlineStatistics returns = new OnlineStatistics();
  private int step;
  private long id, orders, rejections, fills, volume, totalSpread, quoteObservations;
  private long mid = START_PRICE, previousEquity = 1_500_000;
  private double fair = START_PRICE, observedVol = 1, toxicity, imbalance, trend, maxDrawdown;
  private Snapshot current;
  private boolean finalized;
  public Simulator(SimulationConfig config) {
    this(config, OpponentConfig.defaults(), StrategyOptions.defaults(config.defenseEnabled()));
  }
  public Simulator(SimulationConfig config, OpponentConfig opponents, StrategyOptions strategyOptions) {
    this(config, opponents, strategyOptions, StrategyParameters.defaults());
  }
  public Simulator(SimulationConfig config, OpponentConfig opponents, StrategyOptions strategyOptions,
      StrategyParameters parameters) {
    this.config = Objects.requireNonNull(config);
    this.opponents = Objects.requireNonNull(opponents);
    this.strategyOptions = Objects.requireNonNull(strategyOptions);
    this.parameters = Objects.requireNonNull(parameters);
    SplittableRandom root = new SplittableRandom(config.seed());
    priceRandom = root.split();
    flowRandom = root.split();
    liquidityRandom = root.split();
    risk = new RiskManager(RiskManager.Limits.defaults(), config.feeBps(), ledger.initialEquity());
    fillProcessor = new FillProcessor(OURS, ledger, risk, config.feeBps());
    strategy = Strategies.create(config.strategy(), strategyOptions, parameters);
    replenish();
    audit("START", "Seed " + config.seed() + "; price/cash in cents; quantity in units");
    verify();
    current = buildSnapshot();
    history.add(current);
  }
  private String nextId(String prefix) {
    return prefix + (++id);
  }
  private void audit(String type, String message) {
    events.append(step, type, message);
  }
  private String regime() {
    if (!config.regime().equals("MIXED"))
      return config.regime();
    String[] r = {"STABLE", "TRENDING", "MEAN_REVERTING", "HIGH_VOLATILITY", "LOW_LIQUIDITY", "SHOCK",
        "TOXIC", "AGGRESSIVE"};
    return r[Math.min(r.length - 1, (int) ((long) step * r.length / config.steps()))];
  }
  private double normal() {
    double u = Math.max(1e-12, priceRandom.nextDouble());
    return Math.sqrt(-2 * Math.log(u)) * Math.cos(2 * Math.PI * priceRandom.nextDouble());
  }
  private void evolve() {
    String r = regime();
    double sigma = config.volatility() * (r.equals("HIGH_VOLATILITY") ? 3 : 1);
    double drift = r.equals("TRENDING") ? .8 : r.equals("MEAN_REVERTING") ? (START_PRICE - fair) * .025 : 0;
    if (r.equals("SHOCK") && step % Math.max(10, config.steps() / 10) == 0) {
      fair += priceRandom.nextBoolean() ? 150 : -150;
      audit("SHOCK", "Exogenous price jump");
    }
    fair = Math.max(100, Math.min(1_000_000, fair + drift + normal() * sigma));
  }
  private void replenish() {
    // External quotes are finite and expire/replenish; our accepted quotes persist, preserving latency
    // exposure.
    for (var e : book.orders())
      if (e.order().owner().equals(EXTERNAL))
        book.cancel(e.order().id(), EXTERNAL);
    long center = Math.round(fair);
    int liquidity =
        regime().equals("LOW_LIQUIDITY") ? Math.max(1, config.liquidity() / 4) : config.liquidity();
    for (int level = 0; level < 5; level++) {
      long qty = liquidity + liquidityRandom.nextInt(Math.max(1, liquidity));
      long offset = 2 + level * 3;
      consume(book.submit(
          Order.limit(nextId("L"), EXTERNAL, Side.BUY, Math.max(1, center - offset), qty, step + 2L), step));
      consume(
          book.submit(Order.limit(nextId("L"), EXTERNAL, Side.SELL, center + offset, qty, step + 2L), step));
    }
  }
  private void consume(OrderBook.Submission submission) {
    for (Execution e : submission.executions()) {
      boolean maker = e.makerOwner().equals(OURS), taker = e.takerOwner().equals(OURS), ours = maker || taker;
      if (ours) {
        Side side = fillProcessor.apply(e).orElseThrow(
            () -> new IllegalStateException("duplicate exchange execution"));
        fills++;
        volume = Math.addExact(volume, e.quantity());
        audit("FILL", side + " " + e.quantity() + " @ " + e.price() + " (" + e.id() + ")");
      }
      trades.addLast(new TradeView(e.id(), step, e.takerSide().name(), e.price(), e.quantity(), ours));
      while (trades.size() > 100) trades.removeFirst();
    }
  }
  private void cancelOurOrders(String reason) {
    for (var e : book.orders())
      if (e.order().owner().equals(OURS)) {
        book.cancel(e.order().id(), OURS);
        risk.release(e.order().id());
        audit("CANCEL", e.order().id() + " " + reason);
      }
  }
  private void deliver(Pending p) {
    if (risk.halted())
      return;
    cancelOurOrders("quote replacement arrived");
    admit(Side.BUY, p.quote().bid(), p.quote().quantity(), p.observed());
    admit(Side.SELL, p.quote().ask(), p.quote().quantity(), p.observed());
  }
  private void admit(Side side, long price, long qty, long observed) {
    orders++;
    Order order = Order.limit(nextId("M"), OURS, side, price, qty, step + 40L);
    long opposite = book.best(side.opposite());
    if (opposite > 0 && (side == Side.BUY ? price >= opposite : price <= opposite)) {
      rejections++;
      audit("REJECT", "POST_ONLY " + order.id());
      return;
    }
    if (!risk.reserve(order, ledger, mid, observed, step)) {
      rejections++;
      audit("REJECT", risk.status() + " " + order.id());
      return;
    }
    try {
      var result = book.submit(order, step);
      consume(result);
      if (!result.status().equals("OPEN"))
        risk.release(order.id());
      audit("ORDER", order.id() + " " + side + " " + qty + " @ " + price);
    } catch (RuntimeException ex) {
      risk.release(order.id());
      throw ex;
    }
  }
  private void flow() {
    String opposingRegime = config.regime().equals("MIXED") ? "MIXED" : regime();
    var f =
        OpponentModel.next(flowRandom, opponents, opposingRegime, step, config.liquidity(), fair, mid, trend);
    if (f.behavior() == OpponentModel.Behavior.COMPETING_MARKET_MAKER) {
      // A competing two-sided maker shares identical price/FIFO rules and finite resting depth.
      for (var order : book.orders())
        if (order.order().owner().equals("COMPETITOR"))
          book.cancel(order.order().id(), "COMPETITOR");
      long center = Math.max(10, Math.round(mid + Math.max(-3, Math.min(3, trend)) * .5));
      long bid = Math.max(1, center - 3), ask = center + 3;
      long bestAsk = book.best(Side.SELL), bestBid = book.best(Side.BUY);
      if (bestAsk > 0)
        bid = Math.min(bid, bestAsk - 1);
      if (bestBid > 0)
        ask = Math.max(ask, bestBid + 1);
      consume(book.submit(
          Order.limit(nextId("C"), "COMPETITOR", Side.BUY, Math.max(1, bid), f.quantity(), step + 12L),
          step));
      consume(book.submit(
          Order.limit(nextId("C"), "COMPETITOR", Side.SELL, Math.max(bid + 1, ask), f.quantity(), step + 12L),
          step));
      audit("COMPETITOR_QUOTE", "Two-sided competing maker updated public quotes");
      return;
    }
    if (f.spoof()) {
      long price = f.side() == Side.BUY ? Math.max(1, mid - 2) : mid + 2;
      String orderId = nextId("S");
      consume(book.submit(
          Order.limit(orderId, "SPOOFER", f.side(), price, config.liquidity() * 8L, step + 1L), step));
      // Apparent displayed depth is publicly observed before cancellation; no fabricated execution.
      measureBook();
      book.cancel(orderId, "SPOOFER");
      audit("SPOOF_CANCEL", "Displayed liquidity withdrawn");
    }
    int count = f.burst() ? 4 : 1;
    for (int i = 0; i < count; i++)
      consume(book.submit(Order.market(nextId("X"), "FLOW", f.side(), f.quantity()), step));
    double sign = f.side() == Side.BUY ? 1 : -1;
    // Public signed-flow persistence proxy; opponent labels are not exposed to the strategy.
    toxicity = .90 * toxicity + .10 * (Math.signum(trend) == sign ? 1 : 0);
  }
  private void measureBook() {
    long bid = book.best(Side.BUY), ask = book.best(Side.SELL);
    if (bid > 0 && ask > 0) {
      long next = bid + (ask - bid) / 2;
      double delta = next - mid;
      trend = .85 * trend + .15 * delta;
      observedVol = Math.sqrt(.94 * observedVol * observedVol + .06 * delta * delta);
      mid = next;
    }
    long buy = book.depth(Side.BUY, 5).stream().mapToLong(OrderBook.Level::quantity).sum(),
         sell = book.depth(Side.SELL, 5).stream().mapToLong(OrderBook.Level::quantity).sum();
    imbalance = buy + sell == 0 ? 0 : (buy - sell) / (double) (buy + sell);
  }
  private PublicMarket observedMarket() {
    var bid = book.depth(Side.BUY, 1);
    var ask = book.depth(Side.SELL, 1);
    return new PublicMarket(step, mid, book.best(Side.BUY), book.best(Side.SELL), observedVol, imbalance,
        toxicity, trend, bid.isEmpty() ? 0 : bid.getFirst().quantity(),
        ask.isEmpty() ? 0 : ask.getFirst().quantity());
  }
  public Snapshot step() {
    if (finished())
      return current;
    step++;
    for (String expired : book.expire(step)) {
      risk.release(expired);
      audit("EXPIRE", expired);
    }
    evolve();
    replenish();
    measureBook();
    risk.update(ledger, mid);
    if (risk.halted()) {
      cancelOurOrders("circuit breaker");
      pending.clear();
    } else {
      while (!pending.isEmpty() && pending.peekFirst().due() <= step) deliver(pending.removeFirst());
      if (step == 1 || step % 5 == 0) {
        Quote q = strategy.quote(observedMarket(), ledger.inventory(), config.steps() - step);
        pending.addLast(new Pending(step + config.latencySteps(), step, q));
      }
      while (!pending.isEmpty() && pending.peekFirst().due() <= step) deliver(pending.removeFirst());
    }
    flow();
    measureBook();
    risk.update(ledger, mid);
    if (risk.halted()) {
      cancelOurOrders("circuit breaker");
      pending.clear();
    }
    long equity = ledger.equity(mid);
    returns.add(equity - previousEquity);
    previousEquity = equity;
    maxDrawdown = Math.max(maxDrawdown, risk.drawdown(ledger, mid));
    long bid = book.best(Side.BUY), ask = book.best(Side.SELL);
    if (bid > 0 && ask > 0) {
      totalSpread = Math.addExact(totalSpread, ask - bid);
      quoteObservations++;
    }
    if (finished()) {
      cancelOurOrders("simulation end");
      pending.clear();
      audit("RECONCILE", "Final book, reservations and ledger reconciled");
      finalized = true;
    }
    verify();
    current = buildSnapshot();
    int stride = Math.max(1, (config.steps() + 1997) / 1998);
    if (step % stride == 0 || finished())
      history.add(current);
    return current;
  }
  public boolean finished() {
    return step >= config.steps();
  }
  public Snapshot snapshot() {
    return current;
  }
  public SimulationResult run() {
    while (!finished()) step();
    verify();
    if (!finalized)
      throw new IllegalStateException("not reconciled");
    return new SimulationResult(config, summary(), history);
  }
  private void verify() {
    book.verify();
    ledger.verify(mid);
    risk.verify(ledger, book.orders(), OURS);
  }
  private Snapshot buildSnapshot() {
    List<OrderView> active = book.orders()
                                 .stream()
                                 .filter(e -> e.order().owner().equals(OURS))
                                 .map(e
                                     -> new OrderView(e.order().id(), e.order().side().name(),
                                         e.order().price(), e.remaining(), "OPEN"))
                                 .toList();
    long ourBid =
             active.stream().filter(o -> o.side().equals("BUY")).mapToLong(OrderView::price).max().orElse(0),
         ourAsk =
             active.stream().filter(o -> o.side().equals("SELL")).mapToLong(OrderView::price).min().orElse(0);
    return new Snapshot(step, step, mid, book.best(Side.BUY), book.best(Side.SELL), ourBid, ourAsk,
        ledger.cash(), ledger.inventory(), risk.reservedCash(), risk.reservedInventory(), ledger.equity(mid),
        ledger.realizedPnl(), ledger.unrealizedPnl(mid), ledger.fees(), risk.drawdown(ledger, mid), toxicity,
        imbalance, observedVol, regime(), risk.status(), fills, orders, rejections,
        book.depth(Side.BUY, 5).stream().map(l -> new DepthLevel(l.price(), l.quantity())).toList(),
        book.depth(Side.SELL, 5).stream().map(l -> new DepthLevel(l.price(), l.quantity())).toList(),
        List.copyOf(trades), active,
        events.snapshot()
            .stream()
            .map(e -> new AuditEvent(e.sequence(), e.time(), e.type(), e.message()))
            .toList());
  }
  private Map<String, Object> summary() {
    Map<String, Object> s = new LinkedHashMap<>();
    s.put(
        "opponentWeights", opponents.weights().isEmpty() ? "REGIME_DRIVEN" : opponents.weights().toString());
    s.put("opponentQuantityMultiplier", opponents.quantityMultiplier());
    s.put("strategyOptions",
        Map.of("inventorySkew", strategyOptions.inventorySkew(), "volatilitySpread",
            strategyOptions.volatilitySpread(), "toxicityDefense", strategyOptions.toxicityDefense(),
            "trendAdjustment", strategyOptions.trendAdjustment()));
    s.put("strategyParameters",
        Map.of("riskAversion", parameters.riskAversion(), "arrivalDecay", parameters.arrivalDecay(),
            "baseSize", parameters.baseSize(), "fixedHalfSpread", parameters.fixedHalfSpread()));
    s.put("initialEquity", ledger.initialEquity());
    s.put("finalEquity", ledger.equity(mid));
    s.put("pnl", ledger.equity(mid) - ledger.initialEquity());
    s.put("realizedPnl", ledger.realizedPnl());
    s.put("unrealizedPnl", ledger.unrealizedPnl(mid));
    s.put("fees", ledger.fees());
    s.put("maxDrawdown", maxDrawdown);
    s.put("fills", fills);
    s.put("volume", volume);
    s.put("orders", orders);
    s.put("rejections", rejections);
    s.put("inventory", ledger.inventory());
    s.put("meanSpread", quoteObservations == 0 ? 0 : totalSpread / (double) quoteObservations);
    s.put("sharpe", returns.sharpe());
    s.put(
        "sharpeDefinition", "per-step equity-change mean / sample SD * sqrt(observed steps), not annualized");
    s.put("invariantsVerified", true);
    s.put("historySamples", history.size());
    s.put("riskStatus", risk.status());
    return s;
  }
}
