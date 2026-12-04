package com.marketmaker.strategy;

@FunctionalInterface
public interface QuoteIntentStrategy {
  QuoteIntent quote(PublicMarket market, long inventory, long remainingSteps);

  default QuoteDecision decide(PublicMarket market, long inventory, long remainingSteps) {
    var intent = quote(market, inventory, remainingSteps);
    return new QuoteDecision(
        intent,
        intent.bidPrice() == null ? "STRATEGY_OMITTED" : "QUOTED",
        intent.askPrice() == null ? "STRATEGY_OMITTED" : "QUOTED");
  }
}
