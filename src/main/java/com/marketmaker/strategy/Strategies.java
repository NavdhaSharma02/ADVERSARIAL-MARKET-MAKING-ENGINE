package com.marketmaker.strategy;

import java.util.Set;

public final class Strategies {
  public static final Set<String> LEGACY =
      Set.of("FIXED", "INVENTORY", "VOLATILITY", "AVELLANEDA", "ADAPTIVE");
  public static final Set<String> NAMES =
      Set.of(
          "FIXED",
          "INVENTORY",
          "VOLATILITY",
          "AVELLANEDA",
          "ADAPTIVE",
          "ADAPTIVE_CONTROL",
          "ADAPTIVE_FIXED",
          "ADAPTIVE_V2",
          "ADAPTIVE_SIDE_AWARE");

  public static boolean candidate(String name) {
    return "ADAPTIVE_V2".equals(name) || "ADAPTIVE_SIDE_AWARE".equals(name);
  }

  public static QuoteIntentStrategy intentStrategy(
      String name,
      StrategyOptions options,
      StrategyParameters parameters,
      AdaptiveV2Parameters candidateA,
      AdaptiveSideAwareStrategy.Thresholds candidateB,
      int feeBps) {
    return switch (name) {
      case "ADAPTIVE_V2" -> new AdaptiveV2Strategy(candidateA, options, feeBps, 1, 1);
      case "ADAPTIVE_SIDE_AWARE" ->
          new AdaptiveSideAwareStrategy(parameters, options, feeBps, 1, 1, candidateB);
      default -> {
        var legacy = create(name, options, parameters);
        yield (market, inventory, remaining) ->
            QuoteIntent.from(legacy.quote(market, inventory, remaining));
      }
    };
  }

  private Strategies() {}

  /** Integer-tick approximation to A-S with gamma=.05, k=.5 and normalized remaining horizon. */
  public static MarketMakingStrategy create(String name, boolean defenseEnabled) {
    return create(name, StrategyOptions.defaults(defenseEnabled));
  }

  public static MarketMakingStrategy create(String name, StrategyOptions options) {
    return create(name, options, StrategyParameters.defaults());
  }

  public static MarketMakingStrategy create(
      String name, StrategyOptions options, StrategyParameters parameters) {
    java.util.Objects.requireNonNull(options);
    java.util.Objects.requireNonNull(parameters);
    if (!LEGACY.contains(name)
        && !"ADAPTIVE_CONTROL".equals(name)
        && !"ADAPTIVE_FIXED".equals(name))
      throw new IllegalArgumentException("unknown strategy: " + name);
    String policy =
        "ADAPTIVE_CONTROL".equals(name) || "ADAPTIVE_FIXED".equals(name) ? "ADAPTIVE" : name;
    boolean fixedSizing = "ADAPTIVE_FIXED".equals(name);
    return (m, inventory, remaining) -> {
      double sigma = Math.max(0.5, m.volatility()),
          center = m.mid(),
          half = parameters.fixedHalfSpread();
      long qty = parameters.baseSize();
      switch (policy) {
        case "INVENTORY" -> {
          if (options.inventorySkew()) center -= (inventory - 50) * 0.12;
        }
        case "VOLATILITY" -> {
          if (options.volatilitySpread())
            half = Math.max(parameters.fixedHalfSpread(), 1.5 * sigma);
        }
        case "AVELLANEDA", "ADAPTIVE" -> {
          double horizon = Math.max(.05, Math.min(1, remaining / 1000.0)), variance = sigma * sigma;
          if (options.inventorySkew())
            center -= (inventory - 50) * parameters.riskAversion() * variance * horizon;
          half =
              .5
                  * ((options.volatilitySpread()
                          ? parameters.riskAversion() * variance * horizon
                          : 0)
                      + 2
                          / parameters.riskAversion()
                          * Math.log1p(parameters.riskAversion() / parameters.arrivalDecay()));
          if (policy.equals("ADAPTIVE")) {
            // Known fee and configured communication delay are legitimate public venue constraints.
            half += m.feePerUnit() + .2 * sigma * Math.sqrt(m.latencySteps());
            double touchDepth = Math.max(1, Math.min(m.bestBidQuantity(), m.bestAskQuantity()));
            half += Math.min(5, 10 / touchDepth);
            if (options.inventorySkew() && Math.abs(inventory - 50) > 100)
              qty = Math.max(1, qty / 2);
            if (options.weightedTouch()) center += m.microprice() - m.mid();
            if (options.directionalDefense()) {
              half += m.toxicity() * 12 + Math.abs(m.imbalance()) * 3;
            }
            if (options.toxicitySizing()) {
              long toxicityAdjusted =
                  Math.max(
                      1,
                      Math.round(
                          (fixedSizing ? qty : parameters.baseSize()) * (1 - .8 * m.toxicity())));
              qty = toxicityAdjusted;
            }
            if (options.trendAdjustment()) center += Math.max(-8, Math.min(8, m.trend())) * .4;
          }
        }
        default -> {}
      }
      half = Math.min(100, Math.max(1, half));
      center = Math.max(half + 1, Math.min(m.mid() + 100, Math.max(m.mid() - 100, center)));
      long bid = Math.max(1, (long) Math.floor(center - half)),
          ask = Math.max(bid + 1, (long) Math.ceil(center + half));
      // Passive-only at the observed touch. Stale arrivals are checked independently by the
      // exchange.
      if (m.bestAsk() > 0) bid = Math.min(bid, m.bestAsk() - 1);
      if (m.bestBid() > 0) ask = Math.max(ask, m.bestBid() + 1);
      return new Quote(Math.max(1, bid), Math.max(bid + 1, ask), qty);
    };
  }
}
