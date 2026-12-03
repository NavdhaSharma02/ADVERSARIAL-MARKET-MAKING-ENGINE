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
        assertEquals(last.equity() - 1500000, last.realizedPnl() + last.unrealizedPnl() - last.fees());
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
      var s = new Simulator(new SimulationConfig(19, 100, "ADAPTIVE", "STABLE", 2, 1, 4, 5, true),
          com.marketmaker.adversarial.OpponentConfig.only(behavior),
          new com.marketmaker.strategy.StrategyOptions(false, false, false, false));
      assertEquals(true, s.run().summary().get("invariantsVerified"));
    }
  }
  @Test
  void historyBoundAndConfigurationValidation() {
    var r = new Simulator(new SimulationConfig(42, 2200, "ADAPTIVE", "SHOCK", 0, 1, 2, 10, true)).run();
    assertTrue(r.history().size() <= 2000);
    assertEquals(2200, r.history().getLast().step());
    assertThrows(IllegalArgumentException.class,
        () -> new SimulationConfig(0, 9, "FIXED", "STABLE", 0, 0, 1, 1, true));
    assertThrows(IllegalArgumentException.class,
        () -> new SimulationConfig(0, 100, "FIXED", "STABLE", 0, 0, Double.NaN, 1, true));
  }
}
