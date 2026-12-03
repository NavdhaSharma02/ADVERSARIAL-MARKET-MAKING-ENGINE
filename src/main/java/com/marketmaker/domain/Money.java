package com.marketmaker.domain;

import java.math.BigInteger;

public final class Money {
  private Money() {}

  public static long notional(long price, long qty) {
    return Math.multiplyExact(price, qty);
  }

  /**
   * Fees round up per execution; using this on full quantity safely bounds split fills by qty extra
   * cents.
   */
  public static long fee(long notional, int bps) {
    if (notional < 0 || bps < 0 || bps > 10000) throw new IllegalArgumentException("fee bounds");
    return BigInteger.valueOf(notional)
        .multiply(BigInteger.valueOf(bps))
        .add(BigInteger.valueOf(9999))
        .divide(BigInteger.valueOf(10000))
        .longValueExact();
  }

  public static long proRata(long total, long qty, long inventory) {
    return BigInteger.valueOf(total)
        .multiply(BigInteger.valueOf(qty))
        .divide(BigInteger.valueOf(inventory))
        .longValueExact();
  }
}
