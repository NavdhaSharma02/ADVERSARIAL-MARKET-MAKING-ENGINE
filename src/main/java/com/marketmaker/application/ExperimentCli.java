package com.marketmaker.application;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.*;

/** Executes one authorized split and writes immutable, ordered JSON Lines. */
public final class ExperimentCli {
  private ExperimentCli() {}

  public static void main(String[] args) throws Exception {
    if (args.length < 4 || args.length > 5) {
      throw new IllegalArgumentException("STAGE spec.jsonl output.jsonl workers [freeze.json]");
    }
    var stage = ExperimentSpec.Stage.valueOf(args[0]);
    var json = new ObjectMapper();
    Path input = Path.of(args[1]), output = Path.of(args[2]);
    int workers = Integer.parseInt(args[3]);
    if (workers < 1 || workers > 12) throw new IllegalArgumentException("workers outside bounds");
    var specs = new ArrayList<ExperimentSpec>();
    var identities = new HashSet<String>();
    try (var lines = Files.lines(input)) {
      for (String line : (Iterable<String>) lines::iterator) {
        var spec = json.readValue(line, ExperimentSpec.class);
        stage.requireSeed(spec.simulation().seed());
        if (!identities.add(spec.id())) throw new IllegalArgumentException("duplicate run ID");
        specs.add(spec);
      }
    }
    if (specs.isEmpty()) throw new IllegalArgumentException("empty run plan");
    boolean finalStage =
        stage == ExperimentSpec.Stage.FINAL || stage == ExperimentSpec.Stage.PHASE3_FINAL;
    if (finalStage) {
      if (args.length != 5) throw new IllegalArgumentException("frozen manifest required");
      var freeze = json.readTree(Path.of(args[4]).toFile());
      boolean freezeInvalid;
      if (stage == ExperimentSpec.Stage.PHASE3_FINAL) {
        freezeInvalid =
            !freeze.path("eligible").asBoolean(false)
                || !"QUALIFIED".equals(freeze.path("validationDecision").asText())
                || List.of(
                        "invariants",
                        "bothAttributionChannelsReconcile",
                        "deterministicReplay",
                        "positiveMeanPairedExogenousPnl",
                        "paired95PercentConfidenceIntervalAboveZero",
                        "nonTrendingMeanNonnegative",
                        "meanNonnegativeUnderEachMarketModel",
                        "publicNetExecutionContributionPerFilledUnitAtLeast95PercentControl",
                        "exogenousNetExecutionContributionNotWorseByOver0_1CentPerUnit",
                        "normalScenarioFilledQuantityAtLeast25PercentControl",
                        "worstDecileDownsideLossNotWorseByOver10Percent",
                        "p95DrawdownNotWorseByOver0_25PercentagePoints",
                        "meanAbsoluteActiveInventoryNotOver15PercentControl",
                        "runtimeInformationBoundary",
                        "finalSeedsReserved")
                    .stream()
                    .anyMatch(gate -> !freeze.path("validationGates").path(gate).asBoolean(false))
                || specs.stream()
                    .anyMatch(
                        spec -> !spec.revision().equals(freeze.path("codeRevision").asText()))
                || specs.stream()
                    .noneMatch(
                        spec ->
                            spec.simulation().strategy()
                                .equals(freeze.path("selectedStrategy").asText()));
      } else {
        freezeInvalid =
            !freeze.path("eligible").asBoolean(false)
                || List.of(
                        "invariants",
                        "exactAttribution",
                        "deterministicReplay",
                        "positiveMean",
                        "nonNegativeNonTrend",
                        "publicExecutionFloor",
                        "tailLoss",
                        "drawdown",
                        "activeInventory",
                        "normalVolume",
                        "persistentMarket",
                        "stressInvariants",
                        "finalReserved")
                    .stream()
                    .anyMatch(gate -> !freeze.path("validationGates").path(gate).asBoolean(false))
                || specs.stream()
                    .anyMatch(
                        spec -> !spec.revision().equals(freeze.path("revision").asText()));
      }
      if (freezeInvalid
          || !ExperimentRunner.sha256(Files.readAllBytes(input))
              .equals(freeze.path("finalPlanSha256").asText())
          || stage == ExperimentSpec.Stage.PHASE3_FINAL
              && specs.stream()
                  .anyMatch(
                      spec -> !List.of(
                              freeze.path("selectedStrategy").asText(),
                              "ADAPTIVE_CONTROL", "ADAPTIVE_FIXED", "FIXED", "INVENTORY",
                              "VOLATILITY", "AVELLANEDA")
                          .contains(spec.simulation().strategy()))) {
        throw new IllegalArgumentException("final plan does not match the qualified freeze");
      }
    } else if (args.length != 4) {
      throw new IllegalArgumentException("freeze is only valid for final execution");
    }
    Files.createDirectories(output.toAbsolutePath().getParent());
    if (finalStage) {
      if (Files.exists(output)) throw new FileAlreadyExistsException(output.toString());
      claimFinalEvaluation(Path.of(args[4]), output);
    }
    try (var writer = Files.newBufferedWriter(output, StandardOpenOption.CREATE_NEW);
        var pool = Executors.newFixedThreadPool(workers)) {
      int completed = 0;
      for (int first = 0; first < specs.size(); first += workers * 2) {
        var futures = new ArrayList<Future<ExperimentResult>>();
        for (int i = first; i < Math.min(first + workers * 2, specs.size()); i++) {
          var spec = specs.get(i);
          futures.add(
              pool.submit(
                  () -> ExperimentRunner.run(spec, json, stage == ExperimentSpec.Stage.SYSTEMS)));
        }
        for (var future : futures) {
          writer.write(json.writeValueAsString(future.get()));
          writer.newLine();
          completed++;
        }
        writer.flush();
        if (completed == specs.size() || completed % 100 < workers * 2) {
          System.out.printf("%s: %d/%d%n", stage, completed, specs.size());
        }
      }
    }
  }

  static void claimFinalEvaluation(Path freeze, Path output) throws java.io.IOException {
    Path marker = freeze.toAbsolutePath().getParent().resolve("final-evaluation-consumed.txt");
    Files.writeString(
        marker,
        "Final evaluation started. Output: " + output.toAbsolutePath() + "\n",
        StandardOpenOption.CREATE_NEW,
        StandardOpenOption.WRITE);
  }
}
