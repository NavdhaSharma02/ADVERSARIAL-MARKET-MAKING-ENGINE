package com.marketmaker.strategy;

@FunctionalInterface
public interface MarketMakingStrategy {
  Quote quote(PublicMarket market, long inventory, long remainingSteps);
}
