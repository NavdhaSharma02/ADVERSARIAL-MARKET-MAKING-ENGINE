package com.marketmaker.analytics;

/** Public tape/depth-only, interpretable heuristic. A score is not a calibrated probability. */
public final class ToxicityMonitor {
  public record Evidence(
      double score, double signedFlow, double momentum, double depletion, double arrivalAnomaly) {}

  private long buys, sells, arrivals, priorMid, priorDepth;
  private double signedFlow, variance = 1, arrivalMean = 1;
  private Evidence evidence = new Evidence(0, 0, 0, 0, 0);

  public void trade(boolean buy, long quantity) {
    if (quantity <= 0) throw new IllegalArgumentException("quantity");
    if (buy) buys = Math.addExact(buys, quantity);
    else sells = Math.addExact(sells, quantity);
    arrivals++;
  }

  public Evidence observe(long mid, long depth) {
    if (mid <= 0 || depth < 0) throw new IllegalArgumentException("observation");
    double delta = priorMid == 0 ? 0 : mid - priorMid;
    variance = .94 * variance + .06 * delta * delta;
    double total = (double) buys + sells;
    double signed = total == 0 ? 0 : ((double) buys - sells) / total;
    signedFlow = .8 * signedFlow + .2 * signed;
    double momentum = Math.min(1, Math.abs(delta) / (3 * Math.max(.5, Math.sqrt(variance))));
    double depletion =
        priorDepth == 0 ? 0 : Math.max(0, (priorDepth - depth) / (double) priorDepth);
    double anomaly = Math.min(1, Math.max(0, arrivals / Math.max(1, arrivalMean) - 1) / 4);
    boolean agreement = Math.signum(delta) == Math.signum(signedFlow) && delta != 0;
    double score =
        Math.min(
            1,
            .45 * Math.abs(signedFlow) * (agreement ? 1 : .3)
                + .25 * depletion
                + .15 * momentum * Math.abs(signedFlow)
                + .15 * anomaly);
    evidence = new Evidence(score, signedFlow, momentum, depletion, anomaly);
    arrivalMean = .95 * arrivalMean + .05 * arrivals;
    priorMid = mid;
    priorDepth = depth;
    buys = sells = arrivals = 0;
    return evidence;
  }

  public Evidence evidence() {
    return evidence;
  }
}
