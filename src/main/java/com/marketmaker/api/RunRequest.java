package com.marketmaker.api;

import com.marketmaker.adversarial.*;
import com.marketmaker.simulation.*;
import com.marketmaker.strategy.*;
import java.util.*;

/** External DTO, distinct from core state and its stable nine-field config. */
public record RunRequest(
    long seed,
    int steps,
    String strategy,
    String regime,
    int latencySteps,
    int feeBps,
    double volatility,
    int liquidity,
    boolean defenseEnabled,
    Map<String, Double> opponentWeights,
    Double opponentQuantityMultiplier,
    Double riskAversion,
    Double arrivalDecay,
    Integer baseSize,
    Double fixedHalfSpread,
    Boolean weightedTouch,
    Boolean trendAdjustment,
    Boolean inventorySkew,
    Boolean volatilitySpread,
    Boolean directionalDefense,
    Boolean toxicitySizing,
    Boolean empiricalAdverseSelection,
    Boolean preserveQueue) {
  public StrategyOptions options() {
    return new StrategyOptions(
        defaultTo(inventorySkew, true),
        defaultTo(volatilitySpread, true),
        defenseEnabled,
        defaultTo(trendAdjustment, defenseEnabled),
        defaultTo(weightedTouch, defenseEnabled),
        defaultTo(directionalDefense, defenseEnabled),
        defaultTo(toxicitySizing, defenseEnabled),
        defaultTo(empiricalAdverseSelection, false),
        defaultTo(preserveQueue, false));
  }

  private static boolean defaultTo(Boolean value, boolean fallback) {
    return value == null ? fallback : value;
  }

  public SimulationConfig config() {
    return new SimulationConfig(
        seed, steps, strategy, regime, latencySteps, feeBps, volatility, liquidity, defenseEnabled);
  }

  public OpponentConfig opponents() {
    var weights = new EnumMap<OpponentModel.Behavior, Double>(OpponentModel.Behavior.class);
    if (opponentWeights != null)
      opponentWeights.forEach((k, v) -> weights.put(OpponentModel.Behavior.valueOf(k), v));
    return new OpponentConfig(
        weights, opponentQuantityMultiplier == null ? 1 : opponentQuantityMultiplier);
  }

  public StrategyParameters parameters() {
    return new StrategyParameters(
        riskAversion == null ? .05 : riskAversion,
        arrivalDecay == null ? .5 : arrivalDecay,
        baseSize == null ? 5 : baseSize,
        fixedHalfSpread == null ? 3 : fixedHalfSpread);
  }
}
