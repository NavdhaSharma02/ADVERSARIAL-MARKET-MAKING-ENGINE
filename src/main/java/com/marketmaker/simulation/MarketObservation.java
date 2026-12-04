package com.marketmaker.simulation;

/** Touch and displayed depth taken from the same single-writer book state. */
public record MarketObservation(
    long bestBid,
    long bestAsk,
    long bidQuantity,
    long askQuantity,
    double imbalance,
    long step,
    long eventSequence,
    ReferencePrice reference) {
  public boolean twoSided() {
    return reference.valid();
  }

  public long referenceAge() {
    return step - reference.observedStep();
  }
}
