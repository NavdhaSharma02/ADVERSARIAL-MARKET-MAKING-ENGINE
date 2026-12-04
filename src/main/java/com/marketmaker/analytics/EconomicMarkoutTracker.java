package com.marketmaker.analytics;

import com.marketmaker.domain.Side;
import com.marketmaker.simulation.ReferencePrice;
import java.util.*;
import java.util.function.Consumer;

/** Tracks fixed-horizon outcomes independently of valuation and legacy diagnostics. */
public final class EconomicMarkoutTracker {
  public enum Censoring {
    INVALID_FILL_REFERENCE,
    TERMINAL_CENSORING,
    INVALID_HORIZON_REFERENCE
  }

  public record Fill(
      String executionId,
      long step,
      Side side,
      long price,
      long quantity,
      long fee,
      ReferencePrice reference,
      double imbalance,
      double toxicity,
      double predictedAdverseCents) {
    public Fill(
        String executionId,
        long step,
        Side side,
        long price,
        long quantity,
        long fee,
        ReferencePrice reference,
        double imbalance) {
      this(executionId, step, side, price, quantity, fee, reference, imbalance, 0, 0);
    }
  }

  public record Outcome(
      Fill fill,
      int horizon,
      ReferencePrice horizonReference,
      long selection2,
      long gross2,
      long net2) {}

  public record Censored(Fill fill, int horizon, Censoring reason) {}

  public record Counts(Side side, int horizon, long matured, Map<Censoring, Long> censored) {}

  private static final class Tally {
    long matured;
    final EnumMap<Censoring, Long> censored = new EnumMap<>(Censoring.class);
  }

  private static final class Horizon {
    final Deque<Fill> pending = new ArrayDeque<>();
    final EnumMap<Side, Tally> sides = new EnumMap<>(Side.class);

    Horizon() {
      for (Side side : Side.values()) sides.put(side, new Tally());
    }

    void censor(Fill fill, Censoring reason) {
      sides.get(fill.side()).censored.merge(reason, 1L, Math::addExact);
    }
  }

  private final Map<Integer, Horizon> horizons = new LinkedHashMap<>();
  private final Deque<Fill> recent = new ArrayDeque<>();
  private final Consumer<Censored> censored;
  private long completedStep = -1;
  private boolean finished;

  public int pendingLabelCount() {
    return horizons.values().stream().mapToInt(horizon -> horizon.pending.size()).sum();
  }

  public EconomicMarkoutTracker(int... horizons) {
    this(outcome -> {}, horizons);
  }

  public EconomicMarkoutTracker(Consumer<Censored> censored, int... horizons) {
    this.censored = Objects.requireNonNull(censored);
    if (horizons.length == 0) throw new IllegalArgumentException("missing horizons");
    for (int horizon : horizons) {
      if (horizon <= 0 || this.horizons.putIfAbsent(horizon, new Horizon()) != null) {
        throw new IllegalArgumentException("invalid horizon");
      }
    }
  }

  public void fill(Fill fill) {
    if (finished || fill.step() <= completedStep) throw new IllegalStateException("late fill");
    recent.addLast(fill);
    if (recent.size() > 100) recent.removeFirst();
    horizons.forEach(
        (delay, horizon) -> {
          if (fresh(fill.reference(), fill.step())) horizon.pending.addLast(fill);
          else censor(horizon, delay, fill, Censoring.INVALID_FILL_REFERENCE);
        });
  }

  private void censor(Horizon horizon, int delay, Fill fill, Censoring reason) {
    horizon.censor(fill, reason);
    censored.accept(new Censored(fill, delay, reason));
  }

  private static boolean fresh(ReferencePrice reference, long step) {
    return reference.valid() && reference.observedStep() == step;
  }

  public void completeStep(long step, ReferencePrice reference, Consumer<Outcome> eligible) {
    if (finished || step <= completedStep) throw new IllegalStateException("non-increasing clock");
    completedStep = step;
    for (var entry : horizons.entrySet()) {
      int delay = entry.getKey();
      Horizon horizon = entry.getValue();
      while (!horizon.pending.isEmpty() && step - horizon.pending.getFirst().step() >= delay) {
        Fill fill = horizon.pending.removeFirst();
        if (step - fill.step() != delay || !fresh(reference, step)) {
          censor(horizon, delay, fill, Censoring.INVALID_HORIZON_REFERENCE);
          continue;
        }
        long quantity = fill.side() == Side.BUY ? fill.quantity() : -fill.quantity();
        long selection =
            Math.multiplyExact(
                quantity,
                Math.subtractExact(reference.doubledCents(), fill.reference().doubledCents()));
        long gross =
            Math.multiplyExact(
                quantity,
                Math.subtractExact(reference.doubledCents(), Math.multiplyExact(2, fill.price())));
        horizon.sides.get(fill.side()).matured++;
        eligible.accept(
            new Outcome(
                fill,
                delay,
                reference,
                selection,
                gross,
                Math.subtractExact(gross, Math.multiplyExact(2, fill.fee()))));
      }
    }
  }

  public void finish() {
    horizons.forEach(
        (delay, horizon) -> {
          for (Fill fill : horizon.pending)
            censor(horizon, delay, fill, Censoring.TERMINAL_CENSORING);
          horizon.pending.clear();
        });
    finished = true;
  }

  public List<Fill> recentFills() {
    return List.copyOf(recent);
  }

  public List<Counts> summary() {
    var result = new ArrayList<Counts>();
    horizons.forEach(
        (delay, horizon) ->
            horizon.sides.forEach(
                (side, tally) ->
                    result.add(
                        new Counts(
                            side,
                            delay,
                            tally.matured,
                            Collections.unmodifiableMap(new EnumMap<>(tally.censored))))));
    return List.copyOf(result);
  }
}
