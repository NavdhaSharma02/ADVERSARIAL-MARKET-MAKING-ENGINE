package com.marketmaker.application;

import static org.junit.jupiter.api.Assertions.*;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.marketmaker.adversarial.OpponentConfig;
import com.marketmaker.simulation.*;
import com.marketmaker.strategy.*;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ExperimentSeedTest {
  @Test
  void reportsExtremeLatencyPercentileOnlyForSufficientSamples() {
    long[] samples = java.util.stream.LongStream.rangeClosed(1, 10_000).toArray();
    assertEquals(9_990L, ExperimentRunner.stepPercentiles(samples).get("p999"));
    assertFalse(ExperimentRunner.stepPercentiles(new long[] {1, 2, 3}).containsKey("p999"));
  }

  @Test
  void finalPlanWithoutEveryValidationGateIsRejectedBeforeExecution(@TempDir Path directory)
      throws Exception {
    var revision = "a".repeat(40);
    var spec =
        new ExperimentSpec(
            "fixture",
            "fixture",
            revision,
            new SimulationConfig(30001, 10, "FIXED", "STABLE", 0, 0, 0, 30, true),
            OpponentConfig.defaults(),
            StrategyOptions.defaults(true),
            StrategyParameters.defaults(),
            MarketModelOptions.defaults(MarketModel.REFRESH_V1),
            AdaptiveV2Parameters.defaults(),
            AdaptiveSideAwareStrategy.Thresholds.defaults());
    var mapper = new ObjectMapper();
    Path plan = directory.resolve("plan.jsonl");
    Files.writeString(plan, mapper.writeValueAsString(spec) + "\n");
    Path freeze = directory.resolve("freeze.json");
    Files.writeString(
        freeze,
        mapper.writeValueAsString(
            Map.of(
                "eligible",
                true,
                "revision",
                revision,
                "finalPlanSha256",
                ExperimentRunner.sha256(Files.readAllBytes(plan)))));
    assertThrows(
        IllegalArgumentException.class,
        () ->
            ExperimentCli.main(
                new String[] {
                  "FINAL",
                  plan.toString(),
                  directory.resolve("output.jsonl").toString(),
                  "1",
                  freeze.toString()
                }));
    assertFalse(Files.exists(directory.resolve("final-evaluation-consumed.txt")));
  }

  @Test
  void finalEvaluationClaimCannotBeReused(@TempDir Path directory) throws Exception {
    Path freeze = directory.resolve("freeze.json");
    ExperimentCli.claimFinalEvaluation(freeze, directory.resolve("first.jsonl"));
    assertThrows(
        FileAlreadyExistsException.class,
        () -> ExperimentCli.claimFinalEvaluation(freeze, directory.resolve("second.jsonl")));
  }

  @Test
  void phaseThreeFinalSeedRequiresQualifiedFrozenPlan(@TempDir Path directory) throws Exception {
    var revision = "a".repeat(40);
    var spec =
        new ExperimentSpec(
            "final-fixture", "REFRESH_V1/STABLE/NONE", revision,
            new SimulationConfig(30001, 10, "FIXED", "STABLE", 0, 0, 0, 30, true),
            OpponentConfig.defaults(), StrategyOptions.defaults(true), StrategyParameters.defaults(),
            MarketModelOptions.defaults(MarketModel.REFRESH_V1),
            AdaptiveV2Parameters.defaults(), AdaptiveSideAwareStrategy.Thresholds.defaults());
    var mapper = new ObjectMapper();
    var plan = directory.resolve("phase3-final.jsonl");
    Files.writeString(plan, mapper.writeValueAsString(spec) + "\n");
    var freeze = directory.resolve("phase3-freeze.json");
    Files.writeString(freeze, mapper.writeValueAsString(Map.of(
        "eligible", true, "validationDecision", "QUALIFIED", "codeRevision", revision,
        "selectedStrategy", "ADAPTIVE_V2", "validationGates", Map.of(),
        "finalPlanSha256", ExperimentRunner.sha256(Files.readAllBytes(plan)))));
    assertThrows(IllegalArgumentException.class,
        () -> ExperimentCli.main(new String[] {"PHASE3_FINAL", plan.toString(),
            directory.resolve("phase3-result.jsonl").toString(), "1", freeze.toString()}));
    assertFalse(Files.exists(directory.resolve("final-evaluation-consumed.txt")));
  }

  @Test
  void reservedSeedsCannotRunInDevelopmentSplits() {
    for (var stage : ExperimentSpec.Stage.values()) {
      if (stage != ExperimentSpec.Stage.FINAL && stage != ExperimentSpec.Stage.PHASE3_FINAL) {
        assertThrows(IllegalArgumentException.class, () -> stage.requireSeed(30001));
      }
    }
    ExperimentSpec.Stage.SCREENING.requireSeed(10010);
    assertThrows(
        IllegalArgumentException.class, () -> ExperimentSpec.Stage.SCREENING.requireSeed(10011));
    ExperimentSpec.Stage.TRAINING.requireSeed(10030);
    ExperimentSpec.Stage.VALIDATION.requireSeed(20030);
    ExperimentSpec.Stage.STRESS.requireSeed(40020);
    ExperimentSpec.Stage.PHASE3_VALIDATION.requireSeed(50001);
    ExperimentSpec.Stage.PHASE3_VALIDATION.requireSeed(50050);
    assertThrows(
        IllegalArgumentException.class,
        () -> ExperimentSpec.Stage.PHASE3_VALIDATION.requireSeed(50051));
  }
}
