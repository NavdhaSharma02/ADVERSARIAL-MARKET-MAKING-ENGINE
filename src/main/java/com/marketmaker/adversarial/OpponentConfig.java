package com.marketmaker.adversarial;

import java.util.*;

/** Optional explicit mixture. Empty weights selects the regime-driven benchmark schedule. */
public record OpponentConfig(
    Map<OpponentModel.Behavior, Double> weights, double quantityMultiplier) {
  public OpponentConfig {
    var ordered = new EnumMap<OpponentModel.Behavior, Double>(OpponentModel.Behavior.class);
    ordered.putAll(weights);
    weights = Collections.unmodifiableMap(ordered);
    double total = 0;
    for (double v : weights.values()) {
      if (!Double.isFinite(v) || v < 0) throw new IllegalArgumentException("opponent weight");
      total += v;
    }
    if ((!weights.isEmpty() && (!Double.isFinite(total) || total <= 0))
        || !Double.isFinite(quantityMultiplier)
        || quantityMultiplier <= 0
        || quantityMultiplier > 10) throw new IllegalArgumentException("opponent configuration");
  }

  public static OpponentConfig defaults() {
    return new OpponentConfig(Map.of(), 1);
  }

  public static OpponentConfig only(OpponentModel.Behavior behavior) {
    return new OpponentConfig(Map.of(behavior, 1.0), 1);
  }
}
