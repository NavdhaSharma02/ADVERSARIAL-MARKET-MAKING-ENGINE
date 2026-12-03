package com.marketmaker.analytics;
/** Numerically stable Welford moments, used for observed equity changes only. */
public final class OnlineStatistics {
  private long count;
  private double mean, m2;
  public void add(double value) {
    if (!Double.isFinite(value))
      throw new IllegalArgumentException("nonfinite observation");
    count++;
    double delta = value - mean;
    mean += delta / count;
    m2 += delta * (value - mean);
  }
  public long count() {
    return count;
  }
  public double mean() {
    return mean;
  }
  public double variance() {
    return count > 1 ? m2 / (count - 1) : 0;
  }
  public double sharpe() {
    double sd = Math.sqrt(variance());
    return sd == 0 ? 0 : mean / sd * Math.sqrt(count);
  }
}
