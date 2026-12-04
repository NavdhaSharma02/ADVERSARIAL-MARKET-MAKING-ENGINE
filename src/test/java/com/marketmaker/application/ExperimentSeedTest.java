package com.marketmaker.application;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

class ExperimentSeedTest {
  @Test
  void reservedSeedsCannotRunInDevelopmentSplits() {
    for (var stage : ExperimentSpec.Stage.values()) {
      if (stage != ExperimentSpec.Stage.FINAL) {
        assertThrows(IllegalArgumentException.class, () -> stage.requireSeed(30001));
      }
    }
    ExperimentSpec.Stage.SCREENING.requireSeed(10010);
    assertThrows(IllegalArgumentException.class, () -> ExperimentSpec.Stage.SCREENING.requireSeed(10011));
    ExperimentSpec.Stage.TRAINING.requireSeed(10030);
    ExperimentSpec.Stage.VALIDATION.requireSeed(20030);
    ExperimentSpec.Stage.STRESS.requireSeed(40020);
  }
}
