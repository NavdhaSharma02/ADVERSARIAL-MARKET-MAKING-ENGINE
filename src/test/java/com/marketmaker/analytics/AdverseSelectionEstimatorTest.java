package com.marketmaker.analytics;

import static org.junit.jupiter.api.Assertions.*;

import com.marketmaker.domain.Side;
import com.marketmaker.simulation.ReferencePrice;
import org.junit.jupiter.api.Test;

class AdverseSelectionEstimatorTest {
  @Test
  void bucketBoundariesWarmupAndShrinkage() {
    double[] boundaries = {-1, -.6, -.2, .2, .6, 1};
    int[] expected = {0, 1, 2, 3, 4, 4};
    for (int i = 0; i < expected.length; i++) {
      assertEquals(expected[i], AdverseSelectionEstimator.bucket(boundaries[i]));
    }
    var estimator = new AdverseSelectionEstimator();
    for (int i = 0; i < 19; i++) estimator.observe(outcome(Side.BUY, -.6, 196, 10));
    assertEquals(0, estimator.predictCents(Side.BUY, -.6));
    estimator.observe(outcome(Side.BUY, .6, 210, 10));
    assertEquals((76 + 20 * 3.8) / 39 / 2, estimator.predictCents(Side.BUY, -.6), 1e-12);
    assertEquals(0, estimator.predictCents(Side.SELL, -.6));
    for (int i = 0; i < 20; i++) estimator.observe(outcome(Side.SELL, .2, 208, 10));
    assertEquals(4, estimator.predictCents(Side.SELL, .2));
    estimator.observe(outcome(Side.SELL, .2, 190, 5));
    assertEquals(4, estimator.predictCents(Side.SELL, .2));
    assertEquals(0, new AdverseSelectionEstimator().predictCents(Side.SELL, .2));
  }

  private static EconomicMarkoutTracker.Outcome outcome(
      Side side, double imbalance, long result, int delay) {
    var fill =
        new EconomicMarkoutTracker.Fill(
            "exec",
            1,
            side,
            100,
            2,
            0,
            new ReferencePrice(200, 1, 1, true, "PUBLIC_TOUCH"),
            imbalance);
    return new EconomicMarkoutTracker.Outcome(
        fill, delay, new ReferencePrice(result, 1 + delay, 2, true, "PUBLIC_TOUCH"), 0, 0, 0);
  }
}
