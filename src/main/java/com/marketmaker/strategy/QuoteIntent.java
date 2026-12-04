package com.marketmaker.strategy;

/** A passive order proposal. Each side may be omitted independently. */
public record QuoteIntent(Long bidPrice, long bidQuantity, Long askPrice, long askQuantity) {
  public static final QuoteIntent EMPTY = new QuoteIntent(null, 0, null, 0);

  public QuoteIntent {
    validateSide(bidPrice, bidQuantity);
    validateSide(askPrice, askQuantity);
    if (bidPrice != null && askPrice != null && bidPrice >= askPrice) {
      throw new IllegalArgumentException("crossed quote intent");
    }
  }

  private static void validateSide(Long price, long quantity) {
    if (price == null ? quantity != 0 : price <= 0 || quantity <= 0) {
      throw new IllegalArgumentException("invalid quote side");
    }
  }

  public static QuoteIntent from(Quote quote) {
    return new QuoteIntent(quote.bid(), quote.quantity(), quote.ask(), quote.quantity());
  }
}
