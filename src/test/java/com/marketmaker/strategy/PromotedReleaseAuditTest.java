package com.marketmaker.strategy;

import static org.junit.jupiter.api.Assertions.*;

import com.marketmaker.adversarial.OpponentConfig;
import com.marketmaker.simulation.*;
import org.junit.jupiter.api.Test;

class PromotedReleaseAuditTest {
  @Test
  void promotedDefaultsRemainDeterministicAcrossReleaseAuditScenarios() {
    String[] regimes = {"STABLE", "HIGH_VOLATILITY", "LOW_LIQUIDITY", "TOXIC"};
    int scenarios = 0;
    for (var model : MarketModel.values()) {
      for (String regime : regimes) {
        assertDeterministic(model, regime, null, 2, 1, scenarios++);
      }
      assertDeterministic(model, "TRENDING", 1, 2, 1, scenarios++);
      assertDeterministic(model, "TRENDING", -1, 2, 1, scenarios++);
      assertDeterministic(model, "STABLE", null, 20, 1, scenarios++);
      assertDeterministic(model, "STABLE", null, 2, 25, scenarios++);
    }
    assertEquals(16, scenarios);
  }

  @Test
  void emergencyStopClearsPendingWorkAndLeavesVerifiedLedger() {
    var config = new SimulationConfig(99117, 2_000, "ADAPTIVE_V2", "MIXED", 5, 2, 2, 30, true);
    var simulator = new Simulator(config);
    var stopped = simulator.stop();
    assertTrue(simulator.finished());
    assertEquals(0, stopped.reservedCash());
    assertEquals(0, stopped.reservedInventory());
    assertEquals(0, stopped.activeOrders().size());
    assertTrue((Boolean) simulator.browserMetrics().get("invariantsVerified"));
  }

  private static void assertDeterministic(
      MarketModel model,
      String regime,
      Integer trend,
      int latency,
      int feeBps,
      int index) {
    var config = new SimulationConfig(70100L + index, 200, "ADAPTIVE_V2", regime,
        latency, feeBps, "HIGH_VOLATILITY".equals(regime) ? 8 : 2,
        "LOW_LIQUIDITY".equals(regime) ? 5 : 30, true);
    var market = new MarketModelOptions(model, .1, 30, 8, 1, trend);
    var first = new Simulator(config, OpponentConfig.defaults(), PromotedStrategyPreset.OPTIONS,
        PromotedStrategyPreset.STRATEGY_PARAMETERS, market, PromotedStrategyPreset.ADAPTIVE_V2,
        PromotedStrategyPreset.ADVERSE_THRESHOLDS).run();
    var second = new Simulator(config, OpponentConfig.defaults(), PromotedStrategyPreset.OPTIONS,
        PromotedStrategyPreset.STRATEGY_PARAMETERS, market, PromotedStrategyPreset.ADAPTIVE_V2,
        PromotedStrategyPreset.ADVERSE_THRESHOLDS).run();
    assertEquals(first, second, model + "/" + regime + "/trend=" + trend
        + "/latency=" + latency + "/fee=" + feeBps);
    assertTrue((Boolean) first.summary().get("invariantsVerified"));
    assertTrue(first.summary().containsKey("exogenousPathSha256"));
  }
}
