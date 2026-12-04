package com.marketmaker.simulation;

import com.marketmaker.accounting.Ledger;
import com.marketmaker.adapter.ExchangeAdapter;
import com.marketmaker.adversarial.OpponentConfig;
import com.marketmaker.adversarial.OpponentModel;
import com.marketmaker.analytics.MarkoutTracker;
import com.marketmaker.analytics.OnlineStatistics;
import com.marketmaker.analytics.PnlAttributionTracker;
import com.marketmaker.analytics.ToxicityMonitor;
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
  private final PnlAttributionTracker publicAttribution =
      new PnlAttributionTracker(ledger.cash(), ledger.inventory(), 2 * START_PRICE);
  private final PnlAttributionTracker exogenousAttribution =
      new PnlAttributionTracker(ledger.cash(), ledger.inventory(), 2 * START_PRICE);
  private final RiskManager risk;
  private final FillProcessor fillProcessor;
  private final MarketMakingStrategy strategy;
  private final Deque<Pending> pending = new ArrayDeque<>();
  private final Deque<TradeView> trades = new ArrayDeque<>();
  private final EventJournal events = new EventJournal(100);
  private final List<Snapshot> history = new ArrayList<>();
  private final OnlineStatistics returns = new OnlineStatistics();
  private final MarkoutTracker markouts = new MarkoutTracker(10);
  private final ToxicityMonitor toxicityMonitor = new ToxicityMonitor();
  private OpponentModel.Behavior lastBehavior;
  private long truePositives, falsePositives, trueNegatives, falseNegatives, nearLimitSteps;
  private double totalInventory, spreadCapture;
  private long maxInventory;

  public List<MarkoutTracker.Markout> markouts() {
    return markouts.recent();
  }

  public ToxicityMonitor.Evidence toxicityEvidence() {
    return toxicityMonitor.evidence();
  }

  private int step;
  private long exchangeSubmissions, acceptedOrderQuantity;
  private long id, orders, rejections, fills, volume, totalSpread, quoteObservations;
  private long observationSequence;
  private long carriedReferenceFills;
  private ReferencePrice publicReference =
      new ReferencePrice(2 * START_PRICE, 0, 0, false, "FUNDED_INITIAL");
  private MarketObservation observation;
  private long lastObservationMid = START_PRICE;
  private long mid = START_PRICE, previousEquity = 1_500_000;
  private double fair = START_PRICE, observedVol = 1, toxicity, imbalance, trend, maxDrawdown;
  private Snapshot current;
  private boolean finalized, stopped;

  public Simulator(SimulationConfig config) {
    this(config, OpponentConfig.defaults(), StrategyOptions.defaults(config.defenseEnabled()));
  }

  public Simulator(
      SimulationConfig config, OpponentConfig opponents, StrategyOptions strategyOptions) {
    this(config, opponents, strategyOptions, StrategyParameters.defaults());
  }

  public Simulator(
      SimulationConfig config,
      OpponentConfig opponents,
      StrategyOptions strategyOptions,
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
    measureBook();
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
    if (!config.regime().equals("MIXED")) return config.regime();
    String[] r = {
      "STABLE",
      "TRENDING",
      "MEAN_REVERTING",
      "HIGH_VOLATILITY",
      "LOW_LIQUIDITY",
      "SHOCK",
      "TOXIC",
      "AGGRESSIVE"
    };
    return r[Math.min(r.length - 1, (int) ((long) step * r.length / config.steps()))];
  }

  private double normal() {
    double u = Math.max(1e-12, priceRandom.nextDouble());
    return Math.sqrt(-2 * Math.log(u)) * Math.cos(2 * Math.PI * priceRandom.nextDouble());
  }

  private void evolve() {
    String r = regime();
    double sigma = config.volatility() * (r.equals("HIGH_VOLATILITY") ? 3 : 1);
    double drift =
        r.equals("TRENDING") ? .8 : r.equals("MEAN_REVERTING") ? (START_PRICE - fair) * .025 : 0;
    if (r.equals("SHOCK") && step % Math.max(10, config.steps() / 10) == 0) {
      fair += priceRandom.nextBoolean() ? 150 : -150;
      audit("SHOCK", "Exogenous price jump");
    }
    fair = Math.max(100, Math.min(1_000_000, fair + drift + normal() * sigma));
    exogenousAttribution.onReferenceChange(Math.round(2 * fair));
  }

  private void replenish() {
    // External quotes are finite and expire/replenish; our accepted quotes persist, preserving
    // latency
    // exposure.
    for (var e : book.orders())
      if (e.order().owner().equals(EXTERNAL)) book.cancel(e.order().id(), EXTERNAL);
    long center = Math.round(fair);
    int liquidity =
        regime().equals("LOW_LIQUIDITY") ? Math.max(1, config.liquidity() / 4) : config.liquidity();
    for (int level = 0; level < 5; level++) {
      long qty = liquidity + liquidityRandom.nextInt(Math.max(1, liquidity));
      long offset = 2 + level * 3;
      submit(
          Order.limit(
              nextId("L"), EXTERNAL, Side.BUY, Math.max(1, center - offset), qty, step + 2L));
      submit(Order.limit(nextId("L"), EXTERNAL, Side.SELL, center + offset, qty, step + 2L));
    }
  }

  private OrderBook.Submission submit(Order order) {
    ReferencePrice reference = observeReference();
    OrderBook.Submission submission = book.submit(order, step);
    consume(submission, reference);
    return submission;
  }

  private ReferencePrice observeReference() {
    return observeReference(book.best(Side.BUY), book.best(Side.SELL));
  }

  private ReferencePrice observeReference(long bid, long ask) {
    publicReference =
        ReferencePrice.fromTouch(bid, ask, step, ++observationSequence, publicReference);
    publicAttribution.onReferenceChange(publicReference.doubledCents());
    return publicReference;
  }

  private void consume(OrderBook.Submission submission, ReferencePrice reference) {
    exchangeSubmissions++;
    for (Execution e : submission.executions()) {
      boolean maker = e.makerOwner().equals(OURS),
          taker = e.takerOwner().equals(OURS),
          ours = maker || taker;
      if (ours) {
        Side side =
            fillProcessor
                .apply(e)
                .orElseThrow(() -> new IllegalStateException("duplicate exchange execution"));
        long fee = Money.fee(Money.notional(e.price(), e.quantity()), config.feeBps());
        publicAttribution.onFill(e.id(), side, e.price(), e.quantity(), fee);
        exogenousAttribution.onFill(e.id(), side, e.price(), e.quantity(), fee);
        if (!reference.valid()) carriedReferenceFills++;
        double exactMid = reference.doubledCents() / 2.0;
        spreadCapture +=
            (side == Side.BUY ? exactMid - e.price() : e.price() - exactMid) * e.quantity();
        markouts.fillExact(
            e.id(), step, side, e.price(), e.quantity(), fee, reference.doubledCents());
        fills++;
        volume = Math.addExact(volume, e.quantity());
        audit("FILL", side + " " + e.quantity() + " @ " + e.price() + " (" + e.id() + ")");
      }
      toxicityMonitor.trade(e.takerSide() == Side.BUY, e.quantity());
      trades.addLast(
          new TradeView(e.id(), step, e.takerSide().name(), e.price(), e.quantity(), ours));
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
    if (risk.halted()) return;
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
      var result = submit(order);
      acceptedOrderQuantity = Math.addExact(acceptedOrderQuantity, qty);
      if (!result.status().equals("OPEN")) risk.release(order.id());
      audit("ORDER", order.id() + " " + side + " " + qty + " @ " + price);
    } catch (RuntimeException ex) {
      risk.release(order.id());
      throw ex;
    }
  }

  private void flow() {
    String opposingRegime = config.regime().equals("MIXED") ? "MIXED" : regime();
    var f =
        OpponentModel.next(
            flowRandom, opponents, opposingRegime, step, config.liquidity(), fair, mid, trend);
    lastBehavior = f.behavior();
    if (f.behavior() == OpponentModel.Behavior.COMPETING_MARKET_MAKER) {
      // A competing two-sided maker shares identical price/FIFO rules and finite resting depth.
      for (var order : book.orders())
        if (order.order().owner().equals("COMPETITOR"))
          book.cancel(order.order().id(), "COMPETITOR");
      long center = Math.max(10, Math.round(mid + Math.max(-3, Math.min(3, trend)) * .5));
      long bid = Math.max(1, center - 3), ask = center + 3;
      long bestAsk = book.best(Side.SELL), bestBid = book.best(Side.BUY);
      if (bestAsk > 0) bid = Math.min(bid, bestAsk - 1);
      if (bestBid > 0) ask = Math.max(ask, bestBid + 1);
      submit(
          Order.limit(
              nextId("C"), "COMPETITOR", Side.BUY, Math.max(1, bid), f.quantity(), step + 12L));
      submit(
          Order.limit(
              nextId("C"),
              "COMPETITOR",
              Side.SELL,
              Math.max(bid + 1, ask),
              f.quantity(),
              step + 12L));
      audit("COMPETITOR_QUOTE", "Two-sided competing maker updated public quotes");
      return;
    }
    if (f.spoof()) {
      long price = f.side() == Side.BUY ? Math.max(1, mid - 2) : mid + 2;
      String orderId = nextId("S");
      submit(Order.limit(orderId, "SPOOFER", f.side(), price, config.liquidity() * 8L, step + 1L));
      // Apparent displayed depth is publicly observed before cancellation; no fabricated execution.
      measureBook();
      book.cancel(orderId, "SPOOFER");
      audit("SPOOF_CANCEL", "Displayed liquidity withdrawn");
    }
    int count = f.burst() ? 4 : 1;
    for (int i = 0; i < count; i++)
      submit(Order.market(nextId("X"), "FLOW", f.side(), f.quantity()));
  }

  private void measureBook() {
    long bid = book.best(Side.BUY), ask = book.best(Side.SELL);
    var bids = book.depth(Side.BUY, 5);
    var asks = book.depth(Side.SELL, 5);
    long buy = bids.stream().mapToLong(OrderBook.Level::quantity).sum();
    long sell = asks.stream().mapToLong(OrderBook.Level::quantity).sum();
    ReferencePrice reference = observeReference(bid, ask);
    mid = reference.doubledCents() / 2;
    imbalance = buy + sell == 0 ? 0 : (buy - sell) / (double) (buy + sell);
    observation =
        new MarketObservation(
            bid,
            ask,
            bids.isEmpty() ? 0 : bids.getFirst().quantity(),
            asks.isEmpty() ? 0 : asks.getFirst().quantity(),
            imbalance,
            step,
            observationSequence,
            reference);
  }

  public MarketObservation marketObservation() {
    return observation;
  }

  private PublicMarket observedMarket() {
    return new PublicMarket(
        observation.step(),
        mid,
        observation.bestBid(),
        observation.bestAsk(),
        observedVol,
        imbalance,
        toxicity,
        trend,
        observation.bidQuantity(),
        observation.askQuantity(),
        Money.fee(mid, config.feeBps()),
        config.latencySteps());
  }

  public Snapshot step() {
    if (finished()) return current;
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
      while (!pending.isEmpty() && pending.peekFirst().due() <= step)
        deliver(pending.removeFirst());
      measureBook();
      if (observation.twoSided() && (step == 1 || step % 5 == 0)) {
        Quote q = strategy.quote(observedMarket(), ledger.inventory(), config.steps() - step);
        pending.addLast(new Pending(step + config.latencySteps(), step, q));
      }
      while (!pending.isEmpty() && pending.peekFirst().due() <= step)
        deliver(pending.removeFirst());
    }
    measureBook();
    flow();
    measureBook();
    double delta = mid - lastObservationMid;
    trend = .85 * trend + .15 * delta;
    observedVol = Math.sqrt(.94 * observedVol * observedVol + .06 * delta * delta);
    lastObservationMid = mid;
    long displayedDepth =
        book.depth(Side.BUY, 5).stream().mapToLong(OrderBook.Level::quantity).sum()
            + book.depth(Side.SELL, 5).stream().mapToLong(OrderBook.Level::quantity).sum();
    var evidence = toxicityMonitor.observe(mid, displayedDepth);
    boolean priorHigh = toxicity >= .55;
    toxicity = evidence.score();
    if (toxicity >= .55 && !priorHigh)
      audit("DEFENSE", "Public flow/depletion signal: " + evidence);
    // Offline label evaluation only. These counters/evidence never enter PublicMarket.
    boolean informed = lastBehavior == OpponentModel.Behavior.INFORMED, detected = toxicity >= .55;
    if (informed) {
      if (detected) truePositives++;
      else falseNegatives++;
    } else {
      if (detected) falsePositives++;
      else trueNegatives++;
    }
    markouts.markExact(step, observation.reference().doubledCents());
    totalInventory += ledger.inventory();
    maxInventory = Math.max(maxInventory, ledger.inventory());
    if (ledger.inventory() >= 180) nearLimitSteps++;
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
    measureBook();
    verify();
    current = buildSnapshot();
    int stride = Math.max(1, (config.steps() + 1997) / 1998);
    if (step % stride == 0 || finished()) history.add(current);
    return current;
  }

  public boolean finished() {
    return stopped || step >= config.steps();
  }

  public Snapshot stop() {
    if (finished()) return current;
    stopped = true;
    cancelOurOrders("emergency stop");
    pending.clear();
    audit("STOP", "Accepted orders canceled and intentions cleared");
    measureBook();
    verify();
    finalized = true;
    current = buildSnapshot();
    history.add(current);
    return current;
  }

  public Snapshot snapshot() {
    return current;
  }

  public SimulationResult run() {
    while (!finished()) step();
    verify();
    if (!finalized) throw new IllegalStateException("not reconciled");
    return new SimulationResult(config, summary(), history);
  }

  private void verify() {
    book.verify();
    ledger.verify(mid);
    publicAttribution.verify(ledger.cash(), ledger.inventory());
    exogenousAttribution.verify(ledger.cash(), ledger.inventory());
    risk.verify(ledger, book.orders(), OURS);
  }

  private Snapshot buildSnapshot() {
    List<OrderView> active =
        book.orders().stream()
            .filter(e -> e.order().owner().equals(OURS))
            .map(
                e ->
                    new OrderView(
                        e.order().id(),
                        e.order().side().name(),
                        e.order().price(),
                        e.remaining(),
                        "OPEN"))
            .toList();
    long
        ourBid =
            active.stream()
                .filter(o -> o.side().equals("BUY"))
                .mapToLong(OrderView::price)
                .max()
                .orElse(0),
        ourAsk =
            active.stream()
                .filter(o -> o.side().equals("SELL"))
                .mapToLong(OrderView::price)
                .min()
                .orElse(0);
    return new Snapshot(
        step,
        step,
        mid,
        book.best(Side.BUY),
        book.best(Side.SELL),
        ourBid,
        ourAsk,
        ledger.cash(),
        ledger.inventory(),
        risk.reservedCash(),
        risk.reservedInventory(),
        ledger.equity(mid),
        ledger.realizedPnl(),
        ledger.unrealizedPnl(mid),
        ledger.fees(),
        risk.drawdown(ledger, mid),
        toxicity,
        imbalance,
        observedVol,
        regime(),
        risk.status(),
        fills,
        orders,
        rejections,
        book.depth(Side.BUY, 5).stream().map(l -> new DepthLevel(l.price(), l.quantity())).toList(),
        book.depth(Side.SELL, 5).stream()
            .map(l -> new DepthLevel(l.price(), l.quantity()))
            .toList(),
        List.copyOf(trades),
        active,
        events.snapshot().stream()
            .map(e -> new AuditEvent(e.sequence(), e.time(), e.type(), e.message()))
            .toList());
  }

  /** Owner-thread only: current verified run metrics, without advancing virtual time. */
  public Map<String, Object> metrics() {
    return java.util.Collections.unmodifiableMap(summary());
  }

  private Map<String, Object> summary() {
    Map<String, Object> s = new LinkedHashMap<>();
    s.put("opponentWeights", opponents.weights().isEmpty() ? "REGIME_DRIVEN" : opponents.weights());
    s.put("opponentQuantityMultiplier", opponents.quantityMultiplier());
    s.put(
        "strategyOptions",
        Map.of(
            "inventorySkew",
            strategyOptions.inventorySkew(),
            "volatilitySpread",
            strategyOptions.volatilitySpread(),
            "toxicityDefense",
            strategyOptions.toxicityDefense(),
            "trendAdjustment",
            strategyOptions.trendAdjustment()));
    s.put(
        "strategyParameters",
        Map.of(
            "riskAversion",
            parameters.riskAversion(),
            "arrivalDecay",
            parameters.arrivalDecay(),
            "baseSize",
            parameters.baseSize(),
            "fixedHalfSpread",
            parameters.fixedHalfSpread()));
    s.put("markouts", markouts.summary());
    s.put("marketObservation", observation);
    s.put("publicAttribution", publicAttribution.snapshot());
    s.put("exogenousAttribution", exogenousAttribution.snapshot());
    s.put("carriedReferenceFills", carriedReferenceFills);
    Map<String, Object> detection = new LinkedHashMap<>();
    detection.put("threshold", .55);
    detection.put(
        "positiveLabel", "INFORMED synthetic behavior only; post-step score; no prediction claim");
    detection.put("truePositives", truePositives);
    detection.put("falsePositives", falsePositives);
    detection.put("trueNegatives", trueNegatives);
    detection.put("falseNegatives", falseNegatives);
    detection.put(
        "precision",
        truePositives + falsePositives == 0
            ? null
            : truePositives / (double) (truePositives + falsePositives));
    detection.put(
        "recall",
        truePositives + falseNegatives == 0
            ? null
            : truePositives / (double) (truePositives + falseNegatives));
    s.put("detection", Collections.unmodifiableMap(detection));
    s.put("averageInventory", step == 0 ? null : totalInventory / step);
    s.put("nearLimitFraction", step == 0 ? null : nearLimitSteps / (double) step);
    s.put(
        "fillRatioDefinition",
        "execution records / order attempts; may exceed one under partial fills");
    s.put("executionRecordsPerOrderAttempt", orders == 0 ? null : fills / (double) orders);
    s.put("fillRatio", s.get("executionRecordsPerOrderAttempt"));
    s.put("completedSteps", step);
    s.put("stoppedEarly", stopped);
    s.put("initialEquity", ledger.initialEquity());
    s.put("finalEquity", ledger.equity(mid));
    s.put("pnl", ledger.equity(mid) - ledger.initialEquity());
    s.put("grossPnl", Math.addExact(ledger.realizedPnl(), ledger.unrealizedPnl(mid)));
    s.put("buyAndHoldPnl", 50 * (mid - START_PRICE));
    s.put(
        "excessPnlOverBuyAndHold",
        ledger.equity(mid) - ledger.initialEquity() - 50 * (mid - START_PRICE));
    s.put("spreadCaptureCentsPerUnit", volume == 0 ? null : spreadCapture / volume);
    s.put("maxInventory", maxInventory);
    s.put("realizedPnl", ledger.realizedPnl());
    s.put("unrealizedPnl", ledger.unrealizedPnl(mid));
    s.put("fees", ledger.fees());
    s.put("maxDrawdown", maxDrawdown);
    s.put("fills", fills);
    s.put("volume", volume);
    s.put("acceptedOrderQuantity", acceptedOrderQuantity);
    s.put("fillRate", acceptedOrderQuantity == 0 ? null : volume / (double) acceptedOrderQuantity);
    s.put(
        "fillRateDefinition",
        "filled units / all admitted order units, including subsequently canceled remainder");
    s.put("orders", orders);
    s.put("exchangeSubmissions", exchangeSubmissions);
    s.put("rejections", rejections);
    s.put("inventory", ledger.inventory());
    s.put("meanSpread", quoteObservations == 0 ? null : totalSpread / (double) quoteObservations);
    s.put("sharpe", returns.sharpe());
    s.put(
        "sharpeDefinition",
        "equity-change mean / sample SD * sqrt(steps); Sharpe-like diagnostic, not conventional"
            + " annualized percentage-return Sharpe");
    s.put("invariantsVerified", true);
    s.put("historySamples", history.size());
    s.put("riskStatus", risk.status());
    return s;
  }
}
