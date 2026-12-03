package com.marketmaker.strategy;

/** Controlled ablations leave the independent risk gate enabled. */
public record StrategyOptions(
    boolean inventorySkew,
    boolean volatilitySpread,
    boolean toxicityDefense,
    boolean trendAdjustment) {
  public static StrategyOptions defaults(boolean defense) {
    return new StrategyOptions(true, true, defense, defense);
  }
}
