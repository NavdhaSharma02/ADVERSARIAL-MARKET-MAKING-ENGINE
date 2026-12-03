package com.marketmaker.strategy;

/**
 * Only observed public information. No fair price, future return, opponent type or random
 * generator.
 */
public record PublicMarket(
    long time,
    long mid,
    long bestBid,
    long bestAsk,
    double volatility,
    double imbalance,
    double toxicity,
    double trend,
    long bestBidQuantity,
    long bestAskQuantity,
    double feePerUnit,
    int latencySteps) {
  public PublicMarket(
      long time,
      long mid,
      long bestBid,
      long bestAsk,
      double volatility,
      double imbalance,
      double toxicity,
      double trend,
      long bestBidQuantity,
      long bestAskQuantity) {
    this(
        time,
        mid,
        bestBid,
        bestAsk,
        volatility,
        imbalance,
        toxicity,
        trend,
        bestBidQuantity,
        bestAskQuantity,
        0,
        0);
  }

  public PublicMarket(
      long time,
      long mid,
      long bestBid,
      long bestAsk,
      double volatility,
      double imbalance,
      double toxicity,
      double trend) {
    this(time, mid, bestBid, bestAsk, volatility, imbalance, toxicity, trend, 1, 1, 0, 0);
  }

  /** Displayed-size weighted touch estimator, not the full transition-model Stoikov microprice. */
  public double microprice() {
    if (bestBid <= 0 || bestAsk <= 0 || bestBidQuantity < 0 || bestAskQuantity < 0) return mid;
    double total = (double) bestBidQuantity + bestAskQuantity;
    if (total == 0) return mid;
    return ((double) bestAsk * bestBidQuantity + (double) bestBid * bestAskQuantity) / total;
  }
}
