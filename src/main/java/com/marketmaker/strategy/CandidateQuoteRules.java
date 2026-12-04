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

  static QuoteDecision passive(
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
      return QuoteDecision.unavailable("NON_FINITE_PRICE_OR_SPREAD");
    }
    long bid =
        (long) Math.floor(Math.min(center - bidSpread, market.bestAsk() - tick) / tick) * tick;
    long ask =
        (long) Math.ceil(Math.max(center + askSpread, market.bestBid() + tick) / tick) * tick;
    long buy = Math.min(buyQuantity, Math.min(20, Math.max(0, 200 - inventory))) / lot * lot;
    long sell = Math.min(sellQuantity, Math.min(20, Math.max(0, inventory))) / lot * lot;
    String bidReason = buy > 0 ? "QUOTED" : inventory >= 200 ? "INVENTORY_LIMIT" : "SIZE_BELOW_LOT";
    String askReason =
        sell > 0 ? "QUOTED" : inventory <= 0 ? "NO_SELL_INVENTORY" : "SIZE_BELOW_LOT";
    if (bid <= 0) {
      buy = 0;
      bidReason = "INVALID_PRICE";
    } else if (bidSpread > maximumSpread) {
      buy = 0;
      bidReason = "MAXIMUM_SPREAD_EXCEEDED";
    }
    if (ask <= 0) {
      sell = 0;
      askReason = "INVALID_PRICE";
    } else if (askSpread > maximumSpread) {
      sell = 0;
      askReason = "MAXIMUM_SPREAD_EXCEEDED";
    }
    if (buy > 0 && sell > 0 && bid >= ask) return QuoteDecision.unavailable("CROSSED_QUOTES");
    return new QuoteDecision(
        new QuoteIntent(buy == 0 ? null : bid, buy, sell == 0 ? null : ask, sell),
        bidReason,
        askReason);
  }
}
