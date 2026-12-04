package com.marketmaker.strategy;

public record AdaptiveV2Parameters(
    double betaW,
    double betaU,
    double inventoryCoefficient,
    double volatilityCoefficient,
    double latencyCoefficient,
    double defenseCoefficient,
    double minHalfSpread,
    double maxHalfSpread,
    long baseQuantity) {
  public AdaptiveV2Parameters {
    for (double value :
        new double[] {
          betaW,
          betaU,
          inventoryCoefficient,
          volatilityCoefficient,
          latencyCoefficient,
          defenseCoefficient,
          minHalfSpread,
          maxHalfSpread
        }) {
      if (!Double.isFinite(value) || value < 0)
        throw new IllegalArgumentException("candidate A parameters");
    }
    if (minHalfSpread <= 0
        || maxHalfSpread < minHalfSpread
        || maxHalfSpread > 100
        || baseQuantity <= 0
        || baseQuantity > 20) throw new IllegalArgumentException("candidate A bounds");
  }

  public static AdaptiveV2Parameters defaults() {
    return new AdaptiveV2Parameters(.5, 0, .12, 1, .2, 8, 2, 100, 5);
  }
}
