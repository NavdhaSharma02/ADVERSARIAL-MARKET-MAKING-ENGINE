package com.marketmaker.strategy;

/** Frozen Phase III application default. Historical runners must pass their recorded values. */
public final class PromotedStrategyPreset {
  public static final String ID = "PHASE3_PROMOTED_ADAPTIVE_V2";
  public static final String STRATEGY = "ADAPTIVE_V2";
  public static final AdaptiveV2Parameters ADAPTIVE_V2 =
      new AdaptiveV2Parameters(1, 0, .24, 1.5, .2, 12, 4, 100, 3);
  public static final StrategyParameters STRATEGY_PARAMETERS =
      new StrategyParameters(.05, .5, 5, 3);
  public static final StrategyOptions OPTIONS =
      new StrategyOptions(true, true, true, false, true, true, true, false, true, 10, false);
  public static final AdaptiveSideAwareStrategy.Thresholds ADVERSE_THRESHOLDS =
      new AdaptiveSideAwareStrategy.Thresholds(2, 4);

  private PromotedStrategyPreset() {}

  public static AdaptiveV2Parameters adaptiveV2For(String strategy) {
    return STRATEGY.equals(strategy) ? ADAPTIVE_V2 : AdaptiveV2Parameters.defaults();
  }

  public static StrategyOptions optionsFor(String strategy, boolean defenseEnabled) {
    if (!STRATEGY.equals(strategy)) return StrategyOptions.defaultsFor(strategy, defenseEnabled);
    if (defenseEnabled) return OPTIONS;
    return new StrategyOptions(true, true, false, false, true, false, false, false, true, 10, false);
  }

  public static boolean matchesAdaptiveV2(AdaptiveV2Parameters value) {
    return ADAPTIVE_V2.equals(value);
  }
}
