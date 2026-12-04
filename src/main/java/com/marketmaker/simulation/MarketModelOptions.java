package com.marketmaker.simulation;

import java.util.Objects;

public record MarketModelOptions(
    MarketModel model,
    double cancellationProbability,
    int externalTtl,
    int repricingTicks,
    int arrivalsPerStep,
    Integer trendDirection) {
  public MarketModelOptions {
    Objects.requireNonNull(model);
    if (!Double.isFinite(cancellationProbability)
        || cancellationProbability < 0
        || cancellationProbability > 1
        || externalTtl < 1
        || repricingTicks < 1
        || arrivalsPerStep < 1
        || arrivalsPerStep > 10
        || trendDirection != null && trendDirection != -1 && trendDirection != 1) {
      throw new IllegalArgumentException("invalid market model options");
    }
  }

  public static MarketModelOptions defaults(MarketModel model) {
    return new MarketModelOptions(model, .10, 30, 8, 1, null);
  }

  public boolean persistent() {
    return model == MarketModel.PERSISTENT_V2;
  }
}
