package com.marketmaker.simulation;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class SimulatorTest {
  @Test
  void deterministicReplayAndSteppedRunAgree() {
    var c = SimulationConfig.defaults();
    var a = new Simulator(c);
    var b = new Simulator(c);
    assertEquals(a.snapshot(), b.snapshot());
    for (int i = 0; i < 100; i++) assertEquals(a.step(), b.step());
    var result = a.run();
    assertEquals(result, b.run());
    assertEquals(result, new Simulator(c).run());
    assertEquals(a.snapshot(), a.step());
  }

  @Test
  void allStrategiesRegimesAndDefenseAblationReconcile() {
    for (String strategy : com.marketmaker.strategy.Strategies.NAMES)
      for (String regime : SimulationConfig.REGIMES) {
        var c = new SimulationConfig(17, 100, strategy, regime, 3, 4, 4, 8, false);
        var s = new Simulator(c);
        var r = s.run();
        var last = s.snapshot();
        assertTrue(last.cash() >= 0);
        assertTrue(last.inventory() >= 0);
        assertEquals(0, last.reservedCash());
        assertEquals(0, last.reservedInventory());
        assertTrue(last.activeOrders().isEmpty());
        assertEquals(
            last.equity() - 1500000, last.realizedPnl() + last.unrealizedPnl() - last.fees());
        assertEquals(true, r.summary().get("invariantsVerified"));
        assertTrue(last.events().size() <= 100);
        assertTrue(last.trades().size() <= 100);
      }
  }

  @Test
  void latencyIsRealAndReturnedViewsImmutable() {
    var s = new Simulator(new SimulationConfig(42, 100, "FIXED", "STABLE", 20, 1, 1, 10, true));
    for (int i = 0; i < 20; i++) {
      var snap = s.step();
      assertEquals(0, snap.orders());
    }
    assertTrue(s.step().orders() > 0);
    assertThrows(UnsupportedOperationException.class, () -> s.snapshot().events().clear());
  }

  @Test
  void eachOpponentAndExplicitAblationsWork() {
    for (var behavior : com.marketmaker.adversarial.OpponentModel.Behavior.values()) {
      var s =
          new Simulator(
              new SimulationConfig(19, 100, "ADAPTIVE", "STABLE", 2, 1, 4, 5, true),
              com.marketmaker.adversarial.OpponentConfig.only(behavior),
              new com.marketmaker.strategy.StrategyOptions(false, false, false, false));
      assertEquals(true, s.run().summary().get("invariantsVerified"));
    }
  }

  @Test
  void historyBoundAndConfigurationValidation() {
    var r =
        new Simulator(new SimulationConfig(42, 2200, "ADAPTIVE", "SHOCK", 0, 1, 2, 10, true)).run();
    assertTrue(r.history().size() <= 2000);
    assertEquals(2200, r.history().getLast().step());
    assertThrows(
        IllegalArgumentException.class,
        () -> new SimulationConfig(0, 9, "FIXED", "STABLE", 0, 0, 1, 1, true));
    assertThrows(
        IllegalArgumentException.class,
        () -> new SimulationConfig(0, 100, "FIXED", "STABLE", 0, 0, Double.NaN, 1, true));
  }

  @org.junit.jupiter.api.Test
  void unchangedMidVolatilityDecaysOncePerVirtualStep() {
    var sim = new Simulator(new SimulationConfig(42, 10, "FIXED", "STABLE", 0, 0, 0, 1000, true));
    org.junit.jupiter.api.Assertions.assertEquals(1.0, sim.snapshot().volatility());
    org.junit.jupiter.api.Assertions.assertEquals(Math.sqrt(.94), sim.step().volatility(), 1e-12);
  }

  @org.junit.jupiter.api.Test
  void emergencyStopCancelsAcceptedOrdersAndReleasesReserves() {
    var sim = new Simulator(new SimulationConfig(42, 1000, "FIXED", "STABLE", 0, 0, 0, 1000, true));
    sim.step();
    sim.stop();
    assertTrue(sim.finished());
    assertTrue(sim.snapshot().activeOrders().isEmpty());
    assertEquals(0, sim.snapshot().reservedCash());
    assertEquals(0, sim.snapshot().reservedInventory());
    assertEquals(true, sim.run().summary().get("stoppedEarly"));
    var immediate = new Simulator(SimulationConfig.defaults());
    immediate.stop();
    assertNull(immediate.run().summary().get("sharpe"));
  }

  @Test
  void coherentObservationsAndTwoAttributionChannelsReconcileThroughoutRun() {
    var sim =
        new Simulator(new SimulationConfig(44, 120, "FIXED", "LOW_LIQUIDITY", 4, 1, 5, 2, true));
    long priorSequence = sim.marketObservation().eventSequence();
    while (!sim.finished()) {
      var snapshot = sim.step();
      var observation = sim.marketObservation();
      assertTrue(observation.eventSequence() > priorSequence);
      priorSequence = observation.eventSequence();
      assertEquals(snapshot.bestBid(), observation.bestBid());
      assertEquals(snapshot.bestAsk(), observation.bestAsk());
      if (observation.twoSided()) {
        assertEquals(
            observation.bestBid() + observation.bestAsk(), observation.reference().doubledCents());
        assertEquals(0, observation.referenceAge());
      }
      for (String channel : java.util.List.of("publicAttribution", "exogenousAttribution")) {
        var attribution =
            (com.marketmaker.analytics.AttributionSnapshot) sim.metrics().get(channel);
        assertEquals(0, attribution.residual2());
        assertEquals(snapshot.cash(), attribution.cash());
        assertEquals(snapshot.inventory(), attribution.inventory());
        if (channel.equals("publicAttribution")) {
          assertEquals(
              attribution.markedEquity2(),
              2 * snapshot.equity() + attribution.legacyEquityBridge2());
        }
      }
    }
  }

  @org.junit.jupiter.api.Test
  void explicitTrendDirectionChangesPublicMarketPathButIsNotAFeatureLabel() {
    var upConfig = new SimulationConfig(50003, 80, "ADAPTIVE_FIXED", "TRENDING", 2, 1, 2, 30, true);
    var downConfig = new SimulationConfig(50003, 80, "ADAPTIVE_FIXED", "TRENDING", 2, 1, 2, 30, true);
    var up = new Simulator(upConfig, com.marketmaker.adversarial.OpponentConfig.defaults(),
        com.marketmaker.strategy.StrategyOptions.defaultsFor("ADAPTIVE_FIXED", true),
        com.marketmaker.strategy.StrategyParameters.defaults(),
        new MarketModelOptions(MarketModel.REFRESH_V1, .10, 30, 8, 1, 1));
    var down = new Simulator(downConfig, com.marketmaker.adversarial.OpponentConfig.defaults(),
        com.marketmaker.strategy.StrategyOptions.defaultsFor("ADAPTIVE_FIXED", true),
        com.marketmaker.strategy.StrategyParameters.defaults(),
        new MarketModelOptions(MarketModel.REFRESH_V1, .10, 30, 8, 1, -1));
    var upSummary = up.run().summary();
    var downSummary = down.run().summary();
    assertEquals(1, upSummary.get("trendDirection"));
    assertEquals(-1, downSummary.get("trendDirection"));
    assertNotEquals(upSummary.get("exogenousPathSha256"), downSummary.get("exogenousPathSha256"));
    var components = java.util.Arrays.stream(com.marketmaker.strategy.PublicMarket.class.getRecordComponents())
        .map(java.lang.reflect.RecordComponent::getName).toList();
    assertFalse(components.contains("regime"));
    assertFalse(components.contains("trendDirection"));
    assertFalse(components.contains("exogenousPrice"));
    assertFalse(components.contains("opponentType"));
  }

  @Test
  void oneSidedBookRetainsTheLastPublicHalfCentReference() {
    var initial = new ReferencePrice(20000, 0, 0, false, "FUNDED_INITIAL");
    var fresh = ReferencePrice.fromTouch(9999, 10000, 4, 12, initial);
    assertEquals(19999, fresh.doubledCents());
    assertTrue(fresh.valid());
    var stale = ReferencePrice.fromTouch(0, 10001, 5, 13, fresh);
    assertFalse(stale.valid());
    assertEquals(19999, stale.doubledCents());
    assertEquals(4, stale.observedStep());
    assertEquals(12, stale.eventSequence());
    assertEquals("CARRIED_FORWARD", stale.source());
  }
}
