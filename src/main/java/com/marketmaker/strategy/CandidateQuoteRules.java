package com.marketmaker.strategy;

/** The local venue exposes one-cent ticks and whole-unit lots. */
final class CandidateQuoteRules {
  private CandidateQuoteRules() {}

  static boolean eligible(PublicMarket market) {
    return market.referenceValid()
        && market.referenceAgeSteps() == 0
        && market.bestBid() > 0
        && market.bestAsk() > market.bestBid();
  }

  static double clamp(double value, double low, double high) {
    return Math.min(high, Math.max(low, value));
  }

  static QuoteIntent passive(
      PublicMarket market,
      double center,
      double bidSpread,
      double askSpread,
      double maximumSpread,
      long buyQuantity,
      long sellQuantity,
      long inventory,
      long tick,
      long lot) {
    if (!Double.isFinite(center) || !Double.isFinite(bidSpread) || !Double.isFinite(askSpread)) {
      return QuoteIntent.EMPTY;
    }
    long bid =
        (long) Math.floor(Math.min(center - bidSpread, market.bestAsk() - tick) / tick) * tick;
    long ask =
        (long) Math.ceil(Math.max(center + askSpread, market.bestBid() + tick) / tick) * tick;
    long buy = Math.min(buyQuantity, Math.min(20, Math.max(0, 200 - inventory))) / lot * lot;
    long sell = Math.min(sellQuantity, Math.min(20, Math.max(0, inventory))) / lot * lot;
    if (bid <= 0 || bidSpread > maximumSpread) buy = 0;
    if (ask <= 0 || askSpread > maximumSpread) sell = 0;
    if (buy > 0 && sell > 0 && bid >= ask) return QuoteIntent.EMPTY;
    return new QuoteIntent(buy == 0 ? null : bid, buy, sell == 0 ? null : ask, sell);
  }
}
