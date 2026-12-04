package com.marketmaker.strategy;

import static com.marketmaker.strategy.CandidateQuoteRules.clamp;

public record AdaptiveV2Strategy(
    AdaptiveV2Parameters parameters, StrategyOptions options, int feeBps, long tick, long lot)
    implements QuoteIntentStrategy {
  public AdaptiveV2Strategy {
    if (tick <= 0 || lot <= 0 || feeBps < 0 || feeBps > 100) {
      throw new IllegalArgumentException("candidate A venue rules");
    }
  }

  @Override
  public QuoteIntent quote(PublicMarket market, long inventory, long remainingSteps) {
    return decide(market, inventory, remainingSteps).intent();
  }

  @Override
  public QuoteDecision decide(PublicMarket market, long inventory, long remainingSteps) {
    if (!CandidateQuoteRules.eligible(market))
      return QuoteDecision.unavailable("INVALID_OR_STALE_REFERENCE");
    double mid = market.referenceMid2() / 2.0;
    double displacement =
        options.weightedTouch() ? parameters.betaW() * (market.microprice() - mid) : 0;
    if (options.trendAdjustment())
      displacement += parameters.betaU() * clamp(market.trend() * 5, -8, 8);
    double center = mid + clamp(displacement, -10, 10);
    if (options.inventorySkew()) center -= parameters.inventoryCoefficient() * (inventory - 50);
    double volatility = market.volatility();
    double base =
        Math.max(
                parameters.minHalfSpread(),
                options.volatilitySpread() ? parameters.volatilityCoefficient() * volatility : 0)
            + Math.ceil(mid * feeBps / 10000)
            + parameters.latencyCoefficient() * volatility * Math.sqrt(market.latencySteps());
    double flow = clamp(market.signedAggressiveFlow(), -1, 1);
    double toxicity = clamp(market.toxicity(), 0, 1);
    double bidRisk = toxicity * Math.max(0, -flow);
    double askRisk = toxicity * Math.max(0, flow);
    if (options.symmetricDefense()) {
      bidRisk = toxicity * Math.abs(flow);
      askRisk = bidRisk;
    }
    double spreadCoefficient =
        options.directionalDefense() || options.symmetricDefense()
            ? parameters.defenseCoefficient()
            : 0;
    double z = options.inventorySkew() ? clamp((inventory - 50) / 100.0, -1, 1) : 0;
    double sizing = options.toxicitySizing() ? .8 : 0;
    long buy =
        (long)
            Math.floor(
                parameters.baseQuantity() * (1 - .8 * Math.max(0, z)) * (1 - sizing * bidRisk));
    long sell =
        (long)
            Math.floor(
                parameters.baseQuantity() * (1 - .8 * Math.max(0, -z)) * (1 - sizing * askRisk));
    return CandidateQuoteRules.passive(
        market,
        center,
        base + spreadCoefficient * bidRisk,
        base + spreadCoefficient * askRisk,
        parameters.maxHalfSpread(),
        buy,
        sell,
        inventory,
        tick,
        lot);
  }
}
