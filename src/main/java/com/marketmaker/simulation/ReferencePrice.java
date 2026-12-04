package com.marketmaker.simulation;

/** An exact public midpoint or the valuation mark retained from the last two-sided book. */
public record ReferencePrice(
    long doubledCents, long observedStep, long eventSequence, boolean valid, String source) {

  static ReferencePrice fromTouch(
      long bid, long ask, long step, long sequence, ReferencePrice prior) {
    if (bid > 0 && ask > bid) {
      return new ReferencePrice(Math.addExact(bid, ask), step, sequence, true, "PUBLIC_TOUCH");
    }
    return new ReferencePrice(
        prior.doubledCents(),
        prior.observedStep(),
        prior.eventSequence(),
        false,
        "FUNDED_INITIAL".equals(prior.source()) ? prior.source() : "CARRIED_FORWARD");
  }
}
