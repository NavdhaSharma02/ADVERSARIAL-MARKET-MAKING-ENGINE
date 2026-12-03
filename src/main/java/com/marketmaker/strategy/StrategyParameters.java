package com.marketmaker.strategy;

/** Finite bounded quoting parameters for explicit train/validation/evaluation calibration. */
public record StrategyParameters(
    double riskAversion, double arrivalDecay, int baseSize, double fixedHalfSpread) {
  public StrategyParameters {
    if (!Double.isFinite(riskAversion)
        || riskAversion < 0.0001
        || riskAversion > 10
        || !Double.isFinite(arrivalDecay)
        || arrivalDecay < 0.0001
        || arrivalDecay > 100
        || baseSize < 1
        || baseSize > 20
        || !Double.isFinite(fixedHalfSpread)
        || fixedHalfSpread < 1
        || fixedHalfSpread > 100)
      throw new IllegalArgumentException("strategy parameters outside bounds");
  }

  public static StrategyParameters defaults() {
    return new StrategyParameters(.05, .5, 5, 3);
  }
}
