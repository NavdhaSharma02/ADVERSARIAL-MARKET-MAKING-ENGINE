package com.marketmaker.analytics;

import com.marketmaker.domain.Side;
import java.util.ArrayList;
import java.util.List;

/** Per-run, execution-count weighted empirical adverse movement at ten steps. */
public final class AdverseSelectionEstimator {
  private static final int PRIOR_STRENGTH = 20;
  private final long[][] counts = new long[2][5];
  private final long[][] adverse2 = new long[2][5];
  private final long[] sideCounts = new long[2];
  private final long[] sideAdverse2 = new long[2];

  public record Bucket(
      Side side, int index, long count, long sumAdverse2, long sideCount, double predictionCents) {}

  public static int bucket(double imbalance) {
    if (!Double.isFinite(imbalance) || imbalance < -1 || imbalance > 1) {
      throw new IllegalArgumentException("depth imbalance");
    }
    if (imbalance < -.6) return 0;
    if (imbalance < -.2) return 1;
    if (imbalance < .2) return 2;
    return imbalance < .6 ? 3 : 4;
  }

  public void observe(EconomicMarkoutTracker.Outcome outcome) {
    if (outcome.horizon() != 10) return;
    Side side = outcome.fill().side();
    if (!outcome.fill().reference().valid()
        || !outcome.horizonReference().valid()
        || outcome.fill().reference().observedStep() != outcome.fill().step()
        || outcome.horizonReference().observedStep() - outcome.fill().step() != 10) {
      throw new IllegalArgumentException("ineligible economic outcome");
    }
    int s = side.ordinal(), b = bucket(outcome.fill().imbalance());
    long movement =
        Math.subtractExact(
            outcome.fill().reference().doubledCents(), outcome.horizonReference().doubledCents());
    long value = Math.max(0, side == Side.BUY ? movement : Math.negateExact(movement));
    long nextCount = Math.addExact(counts[s][b], 1);
    long nextSideCount = Math.addExact(sideCounts[s], 1);
    long nextSum = Math.addExact(adverse2[s][b], value);
    long nextSideSum = Math.addExact(sideAdverse2[s], value);
    counts[s][b] = nextCount;
    sideCounts[s] = nextSideCount;
    adverse2[s][b] = nextSum;
    sideAdverse2[s] = nextSideSum;
  }

  public double predictCents(Side side, double imbalance) {
    return predict(side.ordinal(), bucket(imbalance));
  }

  private double predict(int side, int bucket) {
    if (sideCounts[side] < PRIOR_STRENGTH) return 0;
    double mean2 = sideAdverse2[side] / (double) sideCounts[side];
    return (adverse2[side][bucket] + PRIOR_STRENGTH * mean2)
        / (counts[side][bucket] + (double) PRIOR_STRENGTH)
        / 2;
  }

  public List<Bucket> summary() {
    List<Bucket> result = new ArrayList<>();
    for (Side side : Side.values()) {
      int s = side.ordinal();
      for (int b = 0; b < 5; b++) {
        result.add(new Bucket(side, b, counts[s][b], adverse2[s][b], sideCounts[s], predict(s, b)));
      }
    }
    return List.copyOf(result);
  }
}
