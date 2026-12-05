package com.marketmaker.strategy;

import static org.junit.jupiter.api.Assertions.*;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.marketmaker.api.RunRequest;
import com.marketmaker.simulation.*;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

class PromotedStrategyPresetTest {
  @Test
  void promotedConfigurationMatchesFrozenManifestFieldForField() throws Exception {
    var root = new ObjectMapper().readTree(Path.of("results/phase3/final/frozen-manifest.json").toFile());
    var selected = root.path("configuration").path("adaptive_v2");
    var f = selected.path("features");
    assertEquals(PromotedStrategyPreset.STRATEGY, selected.path("strategy").asText());
    assertEquals(PromotedStrategyPreset.OPTIONS,
        new StrategyOptions(f.path("inventorySkew").asBoolean(), f.path("volatilitySpread").asBoolean(),
            f.path("toxicityDefense").asBoolean(), f.path("trendAdjustment").asBoolean(),
            f.path("weightedTouch").asBoolean(), f.path("directionalDefense").asBoolean(),
            f.path("toxicitySizing").asBoolean(), f.path("empiricalAdverseSelection").asBoolean(),
            f.path("preserveQueue").asBoolean(), f.path("maximumRetainedQuoteAge").asInt(),
            f.path("symmetricDefense").asBoolean(false)));
    var a = selected.path("adaptiveV2");
    assertEquals(PromotedStrategyPreset.ADAPTIVE_V2,
        new AdaptiveV2Parameters(a.path("betaW").asDouble(), a.path("betaU").asDouble(),
            a.path("inventoryCoefficient").asDouble(), a.path("volatilityCoefficient").asDouble(),
            a.path("latencyCoefficient").asDouble(), a.path("defenseCoefficient").asDouble(),
            a.path("minHalfSpread").asDouble(), a.path("maxHalfSpread").asDouble(),
            a.path("baseQuantity").asLong()));
    var p = selected.path("parameters");
    assertEquals(PromotedStrategyPreset.STRATEGY_PARAMETERS,
        new StrategyParameters(p.path("riskAversion").asDouble(), p.path("arrivalDecay").asDouble(),
            p.path("baseSize").asInt(), p.path("fixedHalfSpread").asInt()));
    assertEquals(2, selected.path("adverseThresholds").path("halveTicks").asInt());
    assertEquals(4, selected.path("adverseThresholds").path("oneUnitTicks").asInt());
  }

  @Test
  void defaultSimulatorMatchesExplicitPromotedReplayAndGenericDefaultsRemainStable() {
    var config = new SimulationConfig(42, 2000, "ADAPTIVE_V2", "MIXED", 2, 1, 2, 30, true);
    var defaultResult = new Simulator(config).run();
    var explicitResult = new Simulator(config, com.marketmaker.adversarial.OpponentConfig.defaults(),
        PromotedStrategyPreset.OPTIONS, PromotedStrategyPreset.STRATEGY_PARAMETERS,
        MarketModelOptions.defaults(MarketModel.REFRESH_V1), PromotedStrategyPreset.ADAPTIVE_V2,
        PromotedStrategyPreset.ADVERSE_THRESHOLDS).run();
    assertEquals(defaultResult, explicitResult);
    assertEquals(-2856L, ((Number) defaultResult.summary().get("pnl")).longValue());
    assertEquals(505L, ((Number) defaultResult.summary().get("volume")).longValue());

    var genericResult = new Simulator(config, com.marketmaker.adversarial.OpponentConfig.defaults(),
        StrategyOptions.defaultsFor("ADAPTIVE_V2", true), StrategyParameters.defaults(),
        MarketModelOptions.defaults(MarketModel.REFRESH_V1), AdaptiveV2Parameters.defaults(),
        AdaptiveSideAwareStrategy.Thresholds.defaults()).run();
    assertEquals(-3076L, ((Number) genericResult.summary().get("pnl")).longValue());
    assertEquals(1234L, ((Number) genericResult.summary().get("volume")).longValue());
    assertEquals(new AdaptiveV2Parameters(.5, 0, .12, 1, .2, 8, 2, 100, 5),
        AdaptiveV2Parameters.defaults());
  }

  @Test
  void apiDefaultsPromotedConfigurationButPreservesExplicitOverrides() throws Exception {
    var mapper = new ObjectMapper();
    var request = mapper.readValue("{\"seed\":42,\"steps\":100,\"strategy\":\"ADAPTIVE_V2\",\"regime\":\"STABLE\",\"latencySteps\":2,\"feeBps\":1,\"volatility\":2,\"liquidity\":30,\"defenseEnabled\":true}", RunRequest.class);
    assertEquals(PromotedStrategyPreset.ADAPTIVE_V2, request.candidateA());
    assertEquals(PromotedStrategyPreset.OPTIONS, request.options());
    assertEquals(PromotedStrategyPreset.STRATEGY_PARAMETERS, request.parameters());
    var custom = mapper.readValue("{\"seed\":42,\"steps\":100,\"strategy\":\"ADAPTIVE_V2\",\"regime\":\"STABLE\",\"latencySteps\":2,\"feeBps\":1,\"volatility\":2,\"liquidity\":30,\"defenseEnabled\":true,\"maximumRetainedQuoteAge\":7,\"adaptiveV2\":{\"betaW\":0.75,\"betaU\":0,\"inventoryCoefficient\":0.3,\"volatilityCoefficient\":1.7,\"latencyCoefficient\":0.2,\"defenseCoefficient\":10,\"minHalfSpread\":3,\"maxHalfSpread\":100,\"baseQuantity\":4}}", RunRequest.class);
    assertEquals(.75, custom.candidateA().betaW());
    assertEquals(7, custom.options().maximumRetainedQuoteAge());
  }
}
