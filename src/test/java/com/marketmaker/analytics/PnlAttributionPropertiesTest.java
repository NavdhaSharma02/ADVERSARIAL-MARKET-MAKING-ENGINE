package com.marketmaker.analytics;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.marketmaker.domain.Side;
import net.jqwik.api.ForAll;
import net.jqwik.api.Property;
import net.jqwik.api.constraints.IntRange;

class PnlAttributionPropertiesTest {
  @Property(tries = 200, seed = "20261208")
  void independentlyReconcilesGeneratedPartialRoundTrips(
      @ForAll @IntRange(min = 2, max = 100) int quantity,
      @ForAll @IntRange(min = 1, max = 1000) int buy,
      @ForAll @IntRange(min = 1, max = 1000) int sell,
      @ForAll @IntRange(min = 1, max = 2000) int finalMark2) {
    var tracker = new PnlAttributionTracker(200000, 5, 200);
    tracker.onFill("buy", Side.BUY, buy, quantity, 2);
    tracker.onReferenceChange(finalMark2);
    tracker.onFill("part-1", Side.SELL, sell, 1, 1);
    tracker.onFill("part-2", Side.SELL, sell, quantity - 1, 1);
    long cash = 200000L + (long) quantity * (sell - buy) - 4;
    tracker.verify(cash, 5);
    assertEquals(2 * (cash - 200000) + 5L * (finalMark2 - 200), tracker.snapshot().netPnl2());
  }
}
