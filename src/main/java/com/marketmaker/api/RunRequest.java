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
    Boolean symmetricDefense,
    Boolean toxicitySizing,
    Boolean empiricalAdverseSelection,
    Boolean preserveQueue,
    Integer maximumRetainedQuoteAge,
    MarketModel marketModel,
    Integer trendDirection,
    Double cancellationProbability,
    Integer externalTtl,
    Integer repricingTicks,
    Integer arrivalsPerStep,
    Integer competitorPlacementLatency,
    Integer competitorCancellationLatency,
    AdaptiveV2Parameters adaptiveV2,
    AdaptiveSideAwareStrategy.Thresholds adverseThresholds) {
  public MarketModelOptions marketOptions() {
    return new MarketModelOptions(
        marketModel == null ? MarketModel.REFRESH_V1 : marketModel,
        cancellationProbability == null ? .10 : cancellationProbability,
        externalTtl == null ? 30 : externalTtl,
        repricingTicks == null ? 8 : repricingTicks,
        arrivalsPerStep == null ? 1 : arrivalsPerStep,
        trendDirection,
        competitorPlacementLatency,
        competitorCancellationLatency);
  }

  public AdaptiveV2Parameters candidateA() {
    return adaptiveV2 == null ? PromotedStrategyPreset.adaptiveV2For(strategy) : adaptiveV2;
  }

  public AdaptiveSideAwareStrategy.Thresholds candidateB() {
    return adverseThresholds == null
        ? AdaptiveSideAwareStrategy.Thresholds.defaults()
        : adverseThresholds;
  }

  public StrategyOptions options() {
    var defaults = PromotedStrategyPreset.optionsFor(strategy, defenseEnabled);
    return new StrategyOptions(
        defaultTo(inventorySkew, true),
        defaultTo(volatilitySpread, true),
        defenseEnabled,
        defaultTo(trendAdjustment, defaults.trendAdjustment()),
        defaultTo(weightedTouch, defaults.weightedTouch()),
        defaultTo(directionalDefense, defenseEnabled),
        defaultTo(toxicitySizing, defenseEnabled),
        defaultTo(empiricalAdverseSelection, defaults.empiricalAdverseSelection()),
        defaultTo(preserveQueue, defaults.preserveQueue()),
        maximumRetainedQuoteAge == null ? defaults.maximumRetainedQuoteAge() : maximumRetainedQuoteAge,
        defaultTo(symmetricDefense, false));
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
