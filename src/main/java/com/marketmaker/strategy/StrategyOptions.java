package com.marketmaker.strategy;

/** Controlled ablations leave the independent risk gate enabled. */
public record StrategyOptions(
    boolean inventorySkew,
    boolean volatilitySpread,
    boolean toxicityDefense,
    boolean trendAdjustment,
    boolean weightedTouch,
    boolean directionalDefense,
    boolean toxicitySizing,
    boolean empiricalAdverseSelection,
    boolean preserveQueue,
    int maximumRetainedQuoteAge,
    boolean symmetricDefense) {
  public StrategyOptions {
    if (maximumRetainedQuoteAge <= 0) throw new IllegalArgumentException("retained quote age");
  }

  public StrategyOptions(
      boolean inventorySkew,
      boolean volatilitySpread,
      boolean toxicityDefense,
      boolean trendAdjustment,
      boolean weightedTouch,
      boolean directionalDefense,
      boolean toxicitySizing,
      boolean empiricalAdverseSelection,
      boolean preserveQueue,
      int maximumRetainedQuoteAge) {
    this(
        inventorySkew,
        volatilitySpread,
        toxicityDefense,
        trendAdjustment,
        weightedTouch,
        directionalDefense,
        toxicitySizing,
        empiricalAdverseSelection,
        preserveQueue,
        maximumRetainedQuoteAge,
        false);
  }

  public StrategyOptions(
      boolean inventorySkew,
      boolean volatilitySpread,
      boolean toxicityDefense,
      boolean trendAdjustment,
      boolean weightedTouch,
      boolean directionalDefense,
      boolean toxicitySizing,
      boolean empiricalAdverseSelection,
      boolean preserveQueue) {
    this(
        inventorySkew,
        volatilitySpread,
        toxicityDefense,
        trendAdjustment,
        weightedTouch,
        directionalDefense,
        toxicitySizing,
        empiricalAdverseSelection,
        preserveQueue,
        15);
  }

  public StrategyOptions(
      boolean inventorySkew,
      boolean volatilitySpread,
      boolean toxicityDefense,
      boolean trendAdjustment) {
    this(
        inventorySkew,
        volatilitySpread,
        toxicityDefense,
        trendAdjustment,
        toxicityDefense,
        toxicityDefense,
        toxicityDefense,
        false,
        false);
  }

  public static StrategyOptions defaultsFor(String strategy, boolean defense) {
    if (!Strategies.candidate(strategy)) return defaults(defense);
    return new StrategyOptions(
        true,
        true,
        defense,
        false,
        true,
        defense,
        defense,
        defense && "ADAPTIVE_SIDE_AWARE".equals(strategy),
        true);
  }

  public static StrategyOptions defaults(boolean defense) {
    return new StrategyOptions(true, true, defense, defense);
  }
}
