package com.marketmaker.strategy;

@FunctionalInterface
public interface QuoteIntentStrategy {
  QuoteIntent quote(PublicMarket market, long inventory, long remainingSteps);
}
