package com.marketmaker.application;

import com.marketmaker.adversarial.OpponentConfig;
import com.marketmaker.simulation.*;
import com.marketmaker.strategy.*;
import java.util.Objects;

/** An explicit run contract. The executor never chooses parameters or a seed. */
public record ExperimentSpec(
    String id,
    String cell,
    String revision,
    SimulationConfig simulation,
    OpponentConfig opponents,
    StrategyOptions features,
    StrategyParameters parameters,
    MarketModelOptions market,
    AdaptiveV2Parameters adaptiveV2,
    AdaptiveSideAwareStrategy.Thresholds adverseThresholds) {
  public ExperimentSpec {
    if (id == null
        || id.isBlank()
        || cell == null
        || cell.isBlank()
        || revision == null
        || !revision.matches("[a-f0-9]{40}")) {
      throw new IllegalArgumentException("run identity and source revision are required");
    }
    Objects.requireNonNull(simulation);
    Objects.requireNonNull(opponents);
    Objects.requireNonNull(features);
    Objects.requireNonNull(parameters);
    Objects.requireNonNull(market);
    Objects.requireNonNull(adaptiveV2);
    Objects.requireNonNull(adverseThresholds);
  }

  public enum Stage {
    PILOT(9101, 9110),
    SCREENING(10001, 10010),
    TRAINING(10001, 10030),
    VALIDATION(20001, 20030),
    PHASE3_VALIDATION(50001, 50050),
    FINAL(30001, 30100),
    PHASE3_FINAL(30001, 30100),
    STRESS(40001, 40020),
    SYSTEMS(50001, 50020);

    private final long first;
    private final long last;

    Stage(long first, long last) {
      this.first = first;
      this.last = last;
    }

    public void requireSeed(long seed) {
      if (seed < first || seed > last) {
        throw new IllegalArgumentException("seed outside " + name() + " allocation");
      }
    }
  }
}
