package com.marketmaker.analytics;

import java.util.*;

/** Ten-step outcome strata with fill-count and quantity-weighted selection kept separate. */
public final class DirectionalDefenseMetrics {
  public record Group(
      String axis,
      String bucket,
      long fills,
      long adverseFills,
      long quantity,
      double meanSelectionCents,
      double medianSelectionCents,
      double quantityWeightedSelectionCents,
      double meanPredictedAdverseCents,
      double meanGrossCents,
      double medianGrossCents,
      double meanNetCents,
      double medianNetCents) {}

  private record Key(String axis, String bucket) {}

  private static final class Sample {
    final List<Double> selection = new ArrayList<>();
    final List<Double> gross = new ArrayList<>();
    final List<Double> net = new ArrayList<>();
    long adverse;
    long quantity;
    long weightedSelection2;
    double predictions;

    void add(EconomicMarkoutTracker.Outcome outcome) {
      long qty = outcome.fill().quantity();
      selection.add(outcome.selection2() / (2.0 * qty));
      gross.add(outcome.gross2() / (2.0 * qty));
      net.add(outcome.net2() / (2.0 * qty));
      if (outcome.selection2() < 0) adverse++;
      quantity = Math.addExact(quantity, qty);
      weightedSelection2 = Math.addExact(weightedSelection2, outcome.selection2());
      predictions += outcome.fill().predictedAdverseCents();
    }

    Group group(Key key) {
      return new Group(
          key.axis(),
          key.bucket(),
          selection.size(),
          adverse,
          quantity,
          mean(selection),
          median(selection),
          weightedSelection2 / (2.0 * quantity),
          predictions / selection.size(),
          mean(gross),
          median(gross),
          mean(net),
          median(net));
    }
  }

  private final Map<Key, Sample> groups = new LinkedHashMap<>();

  public void observe(EconomicMarkoutTracker.Outcome outcome) {
    if (outcome.horizon() != 10) return;
    var fill = outcome.fill();
    add("side", fill.side().name(), outcome);
    add("toxicity", Integer.toString(Math.min(4, (int) (fill.toxicity() * 5))), outcome);
    add("imbalance", Integer.toString(AdverseSelectionEstimator.bucket(fill.imbalance())), outcome);
    double predicted = fill.predictedAdverseCents();
    add(
        "predictedAdverseCents",
        predicted == 0 ? "0" : predicted < 2 ? "(0,2)" : predicted < 4 ? "[2,4)" : "4+",
        outcome);
  }

  private void add(String axis, String bucket, EconomicMarkoutTracker.Outcome outcome) {
    groups.computeIfAbsent(new Key(axis, bucket), ignored -> new Sample()).add(outcome);
  }

  public List<Group> summary() {
    return groups.entrySet().stream().map(entry -> entry.getValue().group(entry.getKey())).toList();
  }

  private static double mean(List<Double> values) {
    return values.stream().mapToDouble(Double::doubleValue).average().orElseThrow();
  }

  private static double median(List<Double> values) {
    double[] sorted = values.stream().mapToDouble(Double::doubleValue).sorted().toArray();
    return (sorted[(sorted.length - 1) / 2] + sorted[sorted.length / 2]) / 2;
  }
}
