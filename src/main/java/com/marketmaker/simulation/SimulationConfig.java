package com.marketmaker.simulation;

import com.marketmaker.strategy.Strategies;
import java.util.Set;

public record SimulationConfig(
    long seed,
    int steps,
    String strategy,
    String regime,
    int latencySteps,
    int feeBps,
    double volatility,
    int liquidity,
    boolean defenseEnabled) {
  public static final Set<String> REGIMES =
      Set.of(
          "STABLE",
          "TRENDING",
          "MEAN_REVERTING",
          "HIGH_VOLATILITY",
          "LOW_LIQUIDITY",
          "SHOCK",
          "TOXIC",
          "AGGRESSIVE",
          "MIXED");

  public SimulationConfig {
    if (steps < 10
        || steps > 100000
        || !Strategies.NAMES.contains(strategy)
        || !REGIMES.contains(regime)
        || latencySteps < 0
        || latencySteps > 100
        || feeBps < 0
        || feeBps > 100
        || !Double.isFinite(volatility)
        || volatility < 0
        || volatility > 100
        || liquidity < 1
        || liquidity > 1000) throw new IllegalArgumentException("invalid simulation configuration");
  }

  public static SimulationConfig defaults() {
    return new SimulationConfig(42, 1000, "ADAPTIVE_V2", "MIXED", 2, 1, 2, 12, true);
  }
}
