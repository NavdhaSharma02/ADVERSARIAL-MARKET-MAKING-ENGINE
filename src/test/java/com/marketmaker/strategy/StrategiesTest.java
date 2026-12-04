package com.marketmaker.strategy;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class StrategiesTest {
  @Test
  void weightedTouchUsesOnlyPublicDisplayedSize() {
    var bidHeavy = new PublicMarket(1, 10000, 9990, 10010, 1, 0, 0, 0, 90, 10);
    var askHeavy = new PublicMarket(1, 10000, 9990, 10010, 1, 0, 0, 0, 10, 90);
    assertEquals(10008, bidHeavy.microprice());
    assertEquals(9992, askHeavy.microprice());
    var adaptive = Strategies.create("ADAPTIVE", true);
    assertTrue(adaptive.quote(bidHeavy, 50, 1000).bid() > adaptive.quote(askHeavy, 50, 1000).bid());
    var plain = Strategies.create("AVELLANEDA", false).quote(bidHeavy, 50, 1000);
    var buffered = Strategies.create("ADAPTIVE", false).quote(bidHeavy, 50, 1000);
    assertTrue(buffered.ask() - buffered.bid() >= plain.ask() - plain.bid());
  }

  @Test
  void configurableParametersAffectActualQuotesAndValidateBounds() {
    var m = new PublicMarket(1, 10000, 9990, 10010, 2, 0, 0, 0);
    var q =
        Strategies.create(
                "FIXED", StrategyOptions.defaults(true), new StrategyParameters(.02, .5, 7, 5))
            .quote(m, 50, 1000);
    assertEquals(9995, q.bid());
    assertEquals(10005, q.ask());
    assertEquals(7, q.quantity());
    assertThrows(
        IllegalArgumentException.class, () -> new StrategyParameters(Double.NaN, .5, 5, 3));
    assertThrows(IllegalArgumentException.class, () -> new StrategyParameters(.05, 0, 5, 3));
    assertThrows(IllegalArgumentException.class, () -> new StrategyParameters(.05, .5, 21, 3));
    var c =
        new com.marketmaker.simulation.SimulationConfig(
            7, 50, "ADAPTIVE", "STABLE", 1, 1, 2, 10, true);
    assertEquals(
        true,
        new com.marketmaker.simulation.Simulator(
                c,
                com.marketmaker.adversarial.OpponentConfig.defaults(),
                StrategyOptions.defaults(true),
                new StrategyParameters(.1, .5, 5, 3))
            .run()
            .summary()
            .get("invariantsVerified"));
  }

  @Test
  void adaptiveFixedComposesToxicitySizingAfterInventoryReduction() {
    var market = new PublicMarket(1, 10000, 9990, 10010, 2, 0, 0, 0);
    var options =
        new StrategyOptions(true, true, true, false, true, true, true, false, false, 15);
    var parameters = new StrategyParameters(.05, .5, 5, 3);
    var historical = Strategies.create("ADAPTIVE_CONTROL", options, parameters);
    var fixed = Strategies.create("ADAPTIVE_FIXED", options, parameters);
    assertEquals(5, historical.quote(market, 160, 1000).quantity());
    assertEquals(2, fixed.quote(market, 160, 1000).quantity());
    assertTrue(Strategies.NAMES.contains("ADAPTIVE_FIXED"));
  }
}
