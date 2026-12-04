package com.marketmaker.strategy;

import static com.marketmaker.strategy.CandidateQuoteRules.clamp;

import java.util.Objects;

public record AdaptiveSideAwareStrategy(
    StrategyParameters parameters,
    StrategyOptions options,
    int feeBps,
    long tick,
    long lot,
    Thresholds thresholds)
    implements QuoteIntentStrategy {
  public record Thresholds(double halveTicks, double oneUnitTicks) {
    public Thresholds {
      if (!Double.isFinite(halveTicks)
          || !Double.isFinite(oneUnitTicks)
          || halveTicks <= 0
          || oneUnitTicks <= halveTicks)
        throw new IllegalArgumentException("adverse sizing thresholds");
    }

    public static Thresholds defaults() {
      return new Thresholds(2, 4);
    }
  }

  public AdaptiveSideAwareStrategy {
    Objects.requireNonNull(thresholds);
    if (tick <= 0 || lot <= 0 || feeBps < 0 || feeBps > 100) {
      throw new IllegalArgumentException("candidate B venue rules");
    }
  }

  @Override
  public QuoteIntent quote(PublicMarket market, long inventory, long remaining) {
    return decide(market, inventory, remaining).intent();
  }

  @Override
  public QuoteDecision decide(PublicMarket market, long inventory, long remaining) {
    if (!CandidateQuoteRules.eligible(market))
      return QuoteDecision.unavailable("INVALID_OR_STALE_REFERENCE");
    double mid = market.referenceMid2() / 2.0;
    double sigma = Math.max(.5, market.volatility());
    double horizon = clamp(remaining / 1000.0, .05, 1);
    double gamma = parameters.riskAversion();
    double inventoryRisk = gamma * sigma * sigma * horizon;
    double center = mid;
    if (options.weightedTouch()) center += clamp(market.microprice() - mid, -2 * tick, 2 * tick);
    if (options.inventorySkew()) center -= (inventory - 50) * inventoryRisk;
    if (options.trendAdjustment()) center += .4 * clamp(market.trend(), -8, 8);
    double half = Math.log1p(gamma / parameters.arrivalDecay()) / gamma;
    if (options.volatilitySpread()) half += .5 * inventoryRisk;
    double base =
        Math.max(tick, Math.max(half, Math.ceil(mid * feeBps / 10000)))
            + .2 * sigma * Math.sqrt(market.latencySteps())
            + Math.min(
                5,
                10.0 / Math.max(1, Math.min(market.bestBidQuantity(), market.bestAskQuantity())));
    long size = parameters.baseSize();
    if (options.inventorySkew() && Math.abs(inventory - 50) > 100) size = Math.max(1, size / 2);
    double buyCost = options.empiricalAdverseSelection() ? market.buyAdverseCents() : 0;
    double sellCost = options.empiricalAdverseSelection() ? market.sellAdverseCents() : 0;
    return CandidateQuoteRules.passive(
        market,
        center,
        base + buyCost,
        base + sellCost,
        100,
        quantity(size, buyCost),
        quantity(size, sellCost),
        inventory,
        tick,
        lot);
  }

  long quantity(long size, double cost) {
    if (!options.toxicitySizing() || cost < thresholds.halveTicks() * tick) return size;
    return cost < thresholds.oneUnitTicks() * tick ? (size + 1) / 2 : 1;
  }
}
