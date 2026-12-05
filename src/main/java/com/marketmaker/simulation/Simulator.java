package com.marketmaker.simulation;

import com.marketmaker.accounting.Ledger;
import com.marketmaker.adapter.ExchangeAdapter;
import com.marketmaker.adversarial.OpponentConfig;
import com.marketmaker.adversarial.OpponentModel;
import com.marketmaker.analytics.AdverseSelectionEstimator;
import com.marketmaker.analytics.DirectionalDefenseMetrics;
import com.marketmaker.analytics.EconomicMarkoutTracker;
import com.marketmaker.analytics.MarkoutTracker;
import com.marketmaker.analytics.OnlineStatistics;
import com.marketmaker.analytics.PnlAttributionTracker;
import com.marketmaker.analytics.QuoteOutcome;
import com.marketmaker.analytics.QuoteOutcomeTracker;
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

  private record Competitor(int due, long bid, long ask, long quantity) {}

  private record CompetitorCancellation(int due, List<String> orderIds) {}

  record Pending(int due, long observed, QuoteIntent quote) {}

  private final SimulationConfig config;
  private final MarketModelOptions marketModel;
  private final AdaptiveV2Parameters candidateA;
  private final AdaptiveSideAwareStrategy.Thresholds candidateB;
  private final AdverseSelectionEstimator adverseEstimator = new AdverseSelectionEstimator();
  private final DirectionalDefenseMetrics directionalMetrics = new DirectionalDefenseMetrics();
  private final int trendDirection;
  private final SplittableRandom scheduleRandom;
  private final Deque<Competitor> competitorOrders = new ArrayDeque<>();
  private final Deque<CompetitorCancellation> competitorCancellations = new ArrayDeque<>();
  private final Set<String> displayedPerturbations = new LinkedHashSet<>();
  private final java.security.MessageDigest pathDigest = newPathDigest();
  private final java.nio.ByteBuffer pathBuffer = java.nio.ByteBuffer.allocate(16);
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
  private final QuoteIntentStrategy strategy;
  private final Deque<Pending> pending = new ArrayDeque<>();
  private final Deque<TradeView> trades = new ArrayDeque<>();
  private final EventJournal events = new EventJournal(100);
  private final List<Snapshot> history = new ArrayList<>();
  private final OnlineStatistics returns = new OnlineStatistics();
  private final MarkoutTracker markouts = new MarkoutTracker(10);
  private final QuoteOutcomeTracker quoteOutcomes = new QuoteOutcomeTracker();
  private final EconomicMarkoutTracker economicMarkouts =
      new EconomicMarkoutTracker(quoteOutcomes::censor, 1, 5, 10, 25);
  private final ToxicityMonitor toxicityMonitor = new ToxicityMonitor();
  private OpponentModel.Behavior lastBehavior;
  private long truePositives, falsePositives, trueNegatives, falseNegatives, nearLimitSteps;
  private double totalInventory, totalAbsoluteActiveInventory, spreadCapture;
  private long maxInventory;

  public List<MarkoutTracker.Markout> markouts() {
    return markouts.recent();
  }

  List<EconomicMarkoutTracker.Fill> recentEconomicFills() {
    return economicMarkouts.recentFills();
  }

  public ToxicityMonitor.Evidence toxicityEvidence() {
    return toxicityMonitor.evidence();
  }

  private int step;
  private long exchangeSubmissions, exchangeExecutions, opposingArrivals;
  private long acceptedOrderQuantity, retainedQuotes, cancelledQuotes;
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
  private QuoteIntent lastIntent = QuoteIntent.EMPTY;
  private QuoteDecision lastDecision = QuoteDecision.unavailable("NO_DECISION_YET");
  private long lastIntentStep;
  private boolean finalized, stopped;

  public Simulator(SimulationConfig config) {
    this(
        config,
        OpponentConfig.defaults(),
        PromotedStrategyPreset.optionsFor(config.strategy(), config.defenseEnabled()),
        StrategyParameters.defaults(),
        MarketModelOptions.defaults(MarketModel.REFRESH_V1),
        PromotedStrategyPreset.adaptiveV2For(config.strategy()),
        PromotedStrategyPreset.ADVERSE_THRESHOLDS);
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
    this(
        config,
        opponents,
        strategyOptions,
        parameters,
        MarketModelOptions.defaults(MarketModel.REFRESH_V1));
  }

  public Simulator(
      SimulationConfig config,
      OpponentConfig opponents,
      StrategyOptions strategyOptions,
      StrategyParameters parameters,
      MarketModelOptions marketModel) {
    this(
        config,
        opponents,
        strategyOptions,
        parameters,
        marketModel,
        AdaptiveV2Parameters.defaults(),
        AdaptiveSideAwareStrategy.Thresholds.defaults());
  }

  public Simulator(
      SimulationConfig config,
      OpponentConfig opponents,
      StrategyOptions strategyOptions,
      StrategyParameters parameters,
      MarketModelOptions marketModel,
      AdaptiveV2Parameters candidateA,
      AdaptiveSideAwareStrategy.Thresholds candidateB) {
    this(
        config,
        opponents,
        strategyOptions,
        parameters,
        marketModel,
        candidateA,
        candidateB,
        Strategies.intentStrategy(
            config.strategy(),
            strategyOptions,
            parameters,
            candidateA,
            candidateB,
            config.feeBps()));
  }

  Simulator(
      SimulationConfig config,
      OpponentConfig opponents,
      StrategyOptions strategyOptions,
      StrategyParameters parameters,
      MarketMakingStrategy strategy) {
    this(
        config,
        opponents,
        strategyOptions,
        parameters,
        MarketModelOptions.defaults(MarketModel.REFRESH_V1),
        AdaptiveV2Parameters.defaults(),
        AdaptiveSideAwareStrategy.Thresholds.defaults(),
        (market, inventory, remaining) ->
            QuoteIntent.from(strategy.quote(market, inventory, remaining)));
  }

  private Simulator(
      SimulationConfig config,
      OpponentConfig opponents,
      StrategyOptions strategyOptions,
      StrategyParameters parameters,
      MarketModelOptions marketModel,
      AdaptiveV2Parameters candidateA,
      AdaptiveSideAwareStrategy.Thresholds candidateB,
      QuoteIntentStrategy strategy) {
    this.config = Objects.requireNonNull(config);
    this.opponents = Objects.requireNonNull(opponents);
    this.strategyOptions = Objects.requireNonNull(strategyOptions);
    this.parameters = Objects.requireNonNull(parameters);
    this.marketModel = Objects.requireNonNull(marketModel);
    this.candidateA = Objects.requireNonNull(candidateA);
    this.candidateB = Objects.requireNonNull(candidateB);
    SplittableRandom root = new SplittableRandom(config.seed());
    priceRandom = root.split();
    flowRandom = root.split();
    liquidityRandom = root.split();
    scheduleRandom = root.split();
    var trendRandom = root.split();
    trendDirection =
        marketModel.trendDirection() != null
            ? marketModel.trendDirection()
            : !marketModel.persistent() || trendRandom.nextBoolean() ? 1 : -1;
    risk = new RiskManager(RiskManager.Limits.defaults(), config.feeBps(), ledger.initialEquity());
    fillProcessor = new FillProcessor(OURS, ledger, risk, config.feeBps());
    this.strategy = Objects.requireNonNull(strategy);
    fingerprintPrice();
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
        r.equals("TRENDING")
            ? .8 * trendDirection
            : r.equals("MEAN_REVERTING") ? (START_PRICE - fair) * .025 : 0;
    if (r.equals("SHOCK") && step % Math.max(10, config.steps() / 10) == 0) {
      fair += priceRandom.nextBoolean() ? 150 : -150;
      audit("SHOCK", "Exogenous price jump");
    }
    fair = Math.max(100, Math.min(1_000_000, fair + drift + normal() * sigma));
    exogenousAttribution.onReferenceChange(Math.round(2 * fair));
    fingerprintPrice();
  }

  private static java.security.MessageDigest newPathDigest() {
    try {
      return java.security.MessageDigest.getInstance("SHA-256");
    } catch (java.security.NoSuchAlgorithmException e) {
      throw new IllegalStateException(e);
    }
  }

  private void fingerprintPrice() {
    pathBuffer.clear();
    pathBuffer.putLong(step).putLong(Double.doubleToLongBits(fair));
    pathDigest.update(pathBuffer.array());
  }

  private String exogenousPathFingerprint() {
    try {
      return HexFormat.of().formatHex(((java.security.MessageDigest) pathDigest.clone()).digest());
    } catch (CloneNotSupportedException e) {
      throw new IllegalStateException("SHA-256 provider must support digest snapshots", e);
    }
  }

  private void replenish() {
    if (marketModel.persistent()) {
      replenishPersistent();
      return;
    }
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

  private void replenishPersistent() {
    long center = Math.round(fair);
    for (var entry : book.orders()) {
      Order order = entry.order();
      if (order.owner().equals(EXTERNAL)
          && PersistentLiquidityPolicy.cancel(
              marketModel, config.seed(), step, order.id(), order.price(), order.side(), center)) {
        book.cancel(order.id(), EXTERNAL);
      }
    }
    int liquidity =
        regime().equals("LOW_LIQUIDITY") ? Math.max(1, config.liquidity() / 4) : config.liquidity();
    Map<Side, Map<Long, Long>> bySide = new EnumMap<>(Side.class);
    for (Side side : Side.values()) bySide.put(side, new HashMap<>());
    for (var order : book.orders()) {
      if (order.order().owner().equals(EXTERNAL))
        bySide
            .get(order.order().side())
            .merge(order.order().price(), order.remaining(), Math::addExact);
    }
    for (int level = 0; level < 5; level++) {
      long target = liquidity + liquidityRandom.nextInt(liquidity);
      for (Side side : Side.values()) {
        long price = PersistentLiquidityPolicy.targetPrice(center, side, level);
        long existing = bySide.get(side).getOrDefault(price, 0L);
        if (existing < target) {
          String name = "P" + (step * 10L + level * 2 + side.ordinal());
          submit(
              Order.limit(
                  name,
                  EXTERNAL,
                  side,
                  price,
                  target - existing,
                  step + (long) marketModel.externalTtl()));
        }
      }
    }
  }

  OrderBook.Submission submit(Order order) {
    long opposite = book.best(order.side().opposite());
    boolean couldExecute =
        opposite > 0
            && (order.market()
                || (order.side() == Side.BUY
                    ? order.price() >= opposite
                    : order.price() <= opposite));
    MarketObservation preMatch = couldExecute ? captureBook() : null;
    if (!couldExecute) observeReference(book.best(Side.BUY), book.best(Side.SELL));
    OrderBook.Submission submission = book.submit(order, step);
    exchangeSubmissions++;
    if (!submission.executions().isEmpty()) consume(submission, Objects.requireNonNull(preMatch));
    return submission;
  }

  private ReferencePrice observeReference(long bid, long ask) {
    publicReference =
        ReferencePrice.fromTouch(bid, ask, step, ++observationSequence, publicReference);
    publicAttribution.onReferenceChange(publicReference.doubledCents());
    return publicReference;
  }

  private void consume(OrderBook.Submission submission, MarketObservation preMatch) {
    ReferencePrice reference = preMatch.reference();
    exchangeExecutions += submission.executions().size();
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
        var fill =
            new EconomicMarkoutTracker.Fill(
                e.id(),
                step,
                side,
                e.price(),
                e.quantity(),
                fee,
                reference,
                preMatch.imbalance(),
                toxicity,
                adverseEstimator.predictCents(side, preMatch.imbalance()));
        quoteOutcomes.fill(maker ? e.makerOrderId() : e.takerOrderId(), fill);
        economicMarkouts.fill(fill);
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
        cancelOwned(e.order(), reason);
      }
  }

  private void cancelOwned(Order order, String reason) {
    if (!book.cancel(order.id(), OURS)) throw new IllegalStateException("owned order disappeared");
    risk.release(order.id());
    quoteOutcomes.cancel(order.id(), step);
    cancelledQuotes++;
    audit("CANCEL", order.id() + " " + reason);
  }

  void deliver(Pending p) {
    if (risk.halted()) return;
    if (!strategyOptions.preserveQueue()) cancelOurOrders("quote replacement arrived");
    var intent = p.quote();
    refreshSide(Side.BUY, intent.bidPrice(), intent.bidQuantity(), p.observed());
    refreshSide(Side.SELL, intent.askPrice(), intent.askQuantity(), p.observed());
  }

  private void refreshSide(Side side, Long price, long quantity, long observed) {
    if (strategyOptions.preserveQueue()) {
      measureBook();
      boolean retained = false;
      var live =
          book.orders().stream()
              .filter(entry -> entry.order().owner().equals(OURS) && entry.order().side() == side)
              .toList();
      for (var entry : live) {
        Order order = entry.order();
        // Owned orders use a fixed 40-step expiry measured from acknowledgement.
        long age = step - (order.expiresAt() - 40);
        if (!retained
            && price != null
            && observation.twoSided()
            && price == order.price()
            && entry.remaining() <= quantity
            && age < strategyOptions.maximumRetainedQuoteAge()
            && risk.canRetain(order, ledger, mid, observed, step)) {
          retainedQuotes++;
          retained = true;
        } else {
          cancelOwned(order, "side refresh");
        }
      }
      if (retained) return;
    }
    if (price != null) admit(side, price, quantity, observed);
  }

  void admit(Side side, long price, long qty, long observed) {
    orders++;
    measureBook();
    if (!observation.twoSided()) {
      rejections++;
      audit("REJECT", "INVALID_ARRIVAL_REFERENCE " + side);
      return;
    }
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
    long queueAhead =
        book.orders().stream()
            .filter(entry -> entry.order().side() == side && entry.order().price() == price)
            .mapToLong(OrderBook.Resting::remaining)
            .sum();
    quoteOutcomes.admit(
        order,
        observed,
        step,
        queueAhead,
        observation.reference(),
        toxicityMonitor.evidence().signedFlow(),
        observation.imbalance(),
        toxicity);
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
      long center = Math.max(10, Math.round(mid + Math.max(-3, Math.min(3, trend)) * .5));
      if (marketModel.competitorCancellationLatency() != null) {
        var ids =
            book.orders().stream()
                .filter(entry -> entry.order().owner().equals("COMPETITOR"))
                .map(entry -> entry.order().id())
                .toList();
        competitorCancellations.addLast(
            new CompetitorCancellation(step + marketModel.competitorCancellationLatency(), ids));
      }
      int placementDelay =
          marketModel.competitorPlacementLatency() == null
              ? (marketModel.persistent() ? config.latencySteps() : 0)
              : marketModel.competitorPlacementLatency();
      competitorOrders.addLast(
          new Competitor(step + placementDelay, Math.max(1, center - 3), center + 3, f.quantity()));
      deliverCompetitors();
      return;
    }
    if (f.spoof()) {
      long price = f.side() == Side.BUY ? Math.max(1, mid - 2) : mid + 2;
      String orderId = nextId("S");
      submit(
          Order.limit(
              orderId,
              "SPOOFER",
              f.side(),
              price,
              config.liquidity() * 8L,
              step + (marketModel.persistent() ? 7L : 1L)));
      // Apparent displayed depth is publicly observed before cancellation; no fabricated execution.
      measureBook();
      if (marketModel.persistent()) displayedPerturbations.add(orderId);
      else withdrawDisplayed(orderId);
    }
    int count = f.burst() ? 4 : 1;
    for (int i = 0; i < count; i++)
      submit(Order.market(nextId("X"), "FLOW", f.side(), f.quantity()));
  }

  private void withdrawDisplayed(String id) {
    if (book.cancel(id, "SPOOFER")) audit("SPOOF_CANCEL", "Displayed liquidity withdrawn " + id);
  }

  private void deliverCompetitors() {
    while (!competitorCancellations.isEmpty() && competitorCancellations.getFirst().due() <= step) {
      for (String orderId : competitorCancellations.removeFirst().orderIds())
        if (book.cancel(orderId, "COMPETITOR"))
          audit(
              "COMPETITOR_CANCEL",
              "Competing order " + orderId + " cancelled after configured delay");
    }
    while (!competitorOrders.isEmpty() && competitorOrders.getFirst().due() <= step) {
      Competitor intended = competitorOrders.removeFirst();
      if (marketModel.competitorCancellationLatency() == null)
        for (var order : book.orders())
          if (order.order().owner().equals("COMPETITOR"))
            book.cancel(order.order().id(), "COMPETITOR");
      long askTouch = book.best(Side.SELL), bidTouch = book.best(Side.BUY);
      long bid = askTouch > 0 ? Math.min(intended.bid(), askTouch - 1) : intended.bid();
      long ask = Math.max(intended.ask(), bidTouch + 1);
      if (bid > 0)
        submit(
            Order.limit(nextId("C"), "COMPETITOR", Side.BUY, bid, intended.quantity(), step + 12L));
      submit(
          Order.limit(
              nextId("C"),
              "COMPETITOR",
              Side.SELL,
              Math.max(bid + 1, ask),
              intended.quantity(),
              step + 12L));
      audit("COMPETITOR_QUOTE", "Two-sided competing maker updated public quotes");
    }
  }

  private void processFlow() {
    for (int i = 0; i < marketModel.arrivalsPerStep(); i++) {
      measureBook();
      flow();
      opposingArrivals++;
    }
  }

  private void measureBook() {
    observation = captureBook();
    mid = observation.reference().doubledCents() / 2;
    imbalance = observation.imbalance();
  }

  private MarketObservation captureBook() {
    long bid = book.best(Side.BUY), ask = book.best(Side.SELL);
    var bids = book.depth(Side.BUY, 5);
    var asks = book.depth(Side.SELL, 5);
    long buy = bids.stream().mapToLong(OrderBook.Level::quantity).sum();
    long sell = asks.stream().mapToLong(OrderBook.Level::quantity).sum();
    ReferencePrice reference = observeReference(bid, ask);
    double depthImbalance = buy + sell == 0 ? 0 : (buy - sell) / (double) (buy + sell);
    return new MarketObservation(
        bid,
        ask,
        bids.isEmpty() ? 0 : bids.getFirst().quantity(),
        asks.isEmpty() ? 0 : asks.getFirst().quantity(),
        depthImbalance,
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
        config.latencySteps(),
        observation.reference().doubledCents(),
        observation.reference().valid(),
        observation.referenceAge(),
        observation.reference().eventSequence(),
        toxicityMonitor.evidence().signedFlow(),
        adverseEstimator.predictCents(Side.BUY, observation.imbalance()),
        adverseEstimator.predictCents(Side.SELL, observation.imbalance()));
  }

  public Snapshot step() {
    if (!finished()) advance(true);
    return current;
  }

  private void advance(boolean snapshotHistory) {
    step++;
    for (String expired : book.expire(step)) {
      risk.release(expired);
      quoteOutcomes.expire(expired, step);
      displayedPerturbations.remove(expired);
      audit("EXPIRE", expired);
    }
    evolve();
    replenish();
    deliverCompetitors();
    boolean flowFirst = marketModel.persistent() && scheduleRandom.nextBoolean();
    measureBook();
    risk.update(ledger, mid);
    if (risk.halted()) {
      cancelOurOrders("circuit breaker");
      pending.clear();
    } else {
      while (!pending.isEmpty() && pending.peekFirst().due() <= step)
        deliver(pending.removeFirst());
    }
    if (flowFirst) processFlow();
    measureBook();
    risk.update(ledger, mid);
    if (risk.halted()) {
      cancelOurOrders("circuit breaker");
      pending.clear();
    } else {
      if (observation.twoSided() && (step == 1 || step % 5 == 0)) {
        lastDecision = strategy.decide(observedMarket(), ledger.inventory(), config.steps() - step);
        QuoteIntent q = lastDecision.intent();
        lastIntent = q;
        lastIntentStep = step;
        pending.addLast(new Pending(step + config.latencySteps(), step, q));
        displayedPerturbations.forEach(this::withdrawDisplayed);
        displayedPerturbations.clear();
      }
      while (!pending.isEmpty() && pending.peekFirst().due() <= step)
        deliver(pending.removeFirst());
    }
    if (!flowFirst) processFlow();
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
    economicMarkouts.completeStep(
        step,
        observation.reference(),
        outcome -> {
          quoteOutcomes.mature(outcome);
          directionalMetrics.observe(outcome);
          adverseEstimator.observe(outcome);
        });
    totalInventory += ledger.inventory();
    totalAbsoluteActiveInventory += Math.abs(ledger.inventory() - 50);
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
      economicMarkouts.finish();
      finalized = true;
    }
    measureBook();
    verify();
    if (snapshotHistory || finished()) {
      current = buildSnapshot();
      int stride = Math.max(1, (config.steps() + 1997) / 1998);
      if (step % stride == 0 || finished()) history.add(current);
    }
  }

  public boolean finished() {
    return stopped || step >= config.steps();
  }

  public Snapshot stop() {
    if (finished()) return current;
    stopped = true;
    economicMarkouts.finish();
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

  /** Bounded publication of exact financial strings for browser clients. */
  public Map<String, Object> browserMetrics() {
    var summary = summary();
    var diagnostics = researchDiagnostics();
    summary.put("publicAttribution", diagnostics.get("publicAttribution"));
    summary.put("exogenousAttribution", diagnostics.get("exogenousAttribution"));
    return Collections.unmodifiableMap(summary);
  }

  public Map<String, Object> researchDiagnostics() {
    var reference = observation.reference();
    var flow = toxicityMonitor.evidence().signedFlow();
    long censored =
        economicMarkouts.summary().stream()
            .flatMap(count -> count.censored().values().stream())
            .mapToLong(Long::longValue)
            .sum();
    return Map.ofEntries(
        Map.entry("version", "AMME_PHASE_II_V1"),
        Map.entry(
            "publicAttribution",
            attributionDto(publicAttribution.snapshot(), "PUBLIC_TOUCH", censored)),
        Map.entry(
            "exogenousAttribution",
            attributionDto(exogenousAttribution.snapshot(), "OFFLINE_EXOGENOUS", censored)),
        Map.entry("quoteIntent", lastIntent),
        Map.entry(
            "quoteReasons",
            Map.of("bid", lastDecision.bidReason(), "ask", lastDecision.askReason())),
        Map.entry("quoteIntentStep", lastIntentStep),
        Map.entry(
            "workingQuoteAges",
            book.orders().stream()
                .filter(entry -> entry.order().owner().equals(OURS))
                .map(
                    entry ->
                        Map.of(
                            "orderId",
                            entry.order().id(),
                            "side",
                            entry.order().side(),
                            "ageSteps",
                            Math.max(0, step - (entry.order().expiresAt() - 40))))
                .toList()),
        Map.entry("reference", reference),
        Map.entry("observationSequence", observation.eventSequence()),
        Map.entry("retainedQuotes", retainedQuotes),
        Map.entry("bidHeuristicRisk", toxicity * Math.max(0, -flow)),
        Map.entry("askHeuristicRisk", toxicity * Math.max(0, flow)),
        Map.entry(
            "bidEstimatedAdverseCents",
            adverseEstimator.predictCents(Side.BUY, observation.imbalance())),
        Map.entry(
            "askEstimatedAdverseCents",
            adverseEstimator.predictCents(Side.SELL, observation.imbalance())));
  }

  private Map<String, Object> attributionDto(
      com.marketmaker.analytics.AttributionSnapshot metric, String policy, long censored) {
    return Map.ofEntries(
        Map.entry("referencePolicy", policy),
        Map.entry("initialEquity2", Long.toString(metric.initialMarkedEquity2())),
        Map.entry("finalEquity2", Long.toString(metric.markedEquity2())),
        Map.entry("executionEdge2", Long.toString(metric.executionEdge2())),
        Map.entry("inventoryRevaluation2", Long.toString(metric.inventoryRevaluation2())),
        Map.entry("fundedInventoryCarry2", Long.toString(metric.fundedInventoryCarry2())),
        Map.entry("activeInventoryCarry2", Long.toString(metric.activeInventoryCarry2())),
        Map.entry("fees2", Long.toString(metric.fees2())),
        Map.entry("netPnl2", Long.toString(metric.netPnl2())),
        Map.entry("reconciliationResidual2", Long.toString(metric.residual2())),
        Map.entry(
            "referenceAgeSteps", "PUBLIC_TOUCH".equals(policy) ? observation.referenceAge() : 0),
        Map.entry(
            "missingReferenceCount", "PUBLIC_TOUCH".equals(policy) ? carriedReferenceFills : 0),
        Map.entry("censoredMarkoutCount", censored));
  }

  public List<QuoteOutcome> quoteOutcomes(String runId, String configurationId) {
    return quoteOutcomes.outcomes(runId, configurationId);
  }

  public Snapshot snapshot() {
    return current;
  }

  /** Evaluate the same transitions while omitting intermediate UI snapshots. */
  public Map<String, Object> runMetrics() {
    return runMetrics(null);
  }

  public Map<String, Object> runMetrics(java.util.function.LongConsumer stepTiming) {
    while (!finished()) {
      if (stepTiming == null) advance(false);
      else {
        long start = System.nanoTime();
        advance(false);
        stepTiming.accept(System.nanoTime() - start);
      }
    }
    verify();
    return metrics();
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
    s.put("strategyOptions", strategyOptions);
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
    s.put("marketModel", marketModel);
    s.put("trendDirection", trendDirection);
    s.put(
        "scheduler",
        marketModel.persistent() ? "SEEDED_FLOW_DECISION_ORDER" : "DECISION_BEFORE_FLOW");
    s.put("exogenousPathSha256", exogenousPathFingerprint());
    s.put("arrivalPolicy", "CURRENT_TWO_SIDED_REFERENCE_AND_ORIGIN_AGE");
    s.put("economicMarkouts", economicMarkouts.summary());
    s.put("quoteOutcomes", quoteOutcomes.summary());
    s.put("empiricalEstimator", adverseEstimator.summary());
    if (finalized) s.put("directionalMarkoutDiagnostics", directionalMetrics.summary());
    if ("ADAPTIVE_V2".equals(config.strategy())) s.put("candidateParameters", candidateA);
    if ("ADAPTIVE_SIDE_AWARE".equals(config.strategy())) s.put("candidateParameters", candidateB);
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
    s.put("meanAbsoluteActiveInventory", step == 0 ? null : totalAbsoluteActiveInventory / step);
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
    s.put("cancellations", cancelledQuotes);
    s.put("retainedQuotes", retainedQuotes);
    s.put("exchangeSubmissions", exchangeSubmissions);
    s.put("exchangeExecutions", exchangeExecutions);
    s.put("opposingArrivals", opposingArrivals);
    s.put("retainedOrderIds", book.retainedOrderIdCount());
    s.put("retainedExecutionIds", ledger.executionCount());
    s.put("pendingEconomicLabels", economicMarkouts.pendingLabelCount());
    s.put("retainedAuditEvents", events.snapshot().size());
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
