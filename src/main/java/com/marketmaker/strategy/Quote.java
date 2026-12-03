package com.marketmaker.strategy;
public record Quote(long bid, long ask, long quantity) {
  public Quote {
    if (bid <= 0 || ask <= bid || quantity <= 0)
      throw new IllegalArgumentException("quote");
  }
}
