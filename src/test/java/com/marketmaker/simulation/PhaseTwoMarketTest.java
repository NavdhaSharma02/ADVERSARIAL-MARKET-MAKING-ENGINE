package com.marketmaker.simulation;

import static org.junit.jupiter.api.Assertions.*;

import com.marketmaker.adversarial.OpponentConfig;
import com.marketmaker.adversarial.OpponentModel;
import com.marketmaker.domain.Order;
import com.marketmaker.domain.Side;
import com.marketmaker.strategy.*;
import org.junit.jupiter.api.Test;

class PhaseTwoMarketTest {
  private static Simulator delayedCompetitor(int placement, int cancellation) {
    var config = new SimulationConfig(1, 20, "FIXED", "STABLE", 0, 0, 0, 30, true);
    return new Simulator(
        config,
        OpponentConfig.only(OpponentModel.Behavior.COMPETING_MARKET_MAKER),
        StrategyOptions.defaultsFor("FIXED", true),
        StrategyParameters.defaults(),
        new MarketModelOptions(
            MarketModel.PERSISTENT_V2, 0, 30, 8, 1, null, placement, cancellation));
  }

  @Test
  void competitorPlacementAndCancellationRespectTheirOwnDelays() {
    var placement = delayedCompetitor(3, 3);
    for (int i = 0; i < 3; i++)
      assertTrue(
          placement.step().events().stream().noneMatch(e -> e.type().equals("COMPETITOR_QUOTE")));
    assertTrue(
        placement.step().events().stream().anyMatch(e -> e.type().equals("COMPETITOR_QUOTE")));

    var cancellation = delayedCompetitor(0, 3);
    for (int i = 0; i < 4; i++)
      assertTrue(
          cancellation.step().events().stream()
              .noneMatch(e -> e.type().equals("COMPETITOR_CANCEL")));
    assertTrue(
        cancellation.step().events().stream().anyMatch(e -> e.type().equals("COMPETITOR_CANCEL")));
    assertEquals(delayedCompetitor(3, 3).run(), delayedCompetitor(3, 3).run());
  }

  private static Simulator persistent(String strategy, int direction) {
    var config = new SimulationConfig(10000, 100, strategy, "TRENDING", 2, 1, 0, 30, true);
    return new Simulator(
        config,
        OpponentConfig.defaults(),
        StrategyOptions.defaultsFor(strategy, true),
        StrategyParameters.defaults(),
        new MarketModelOptions(MarketModel.PERSISTENT_V2, 0, 30, 8, 1, direction));
  }

  @Test
  void candidatePoliciesShareFullExogenousPathAndReplay() {
    var first = persistent("ADAPTIVE_V2", 1).run();
    var second = persistent("ADAPTIVE_SIDE_AWARE", 1).run();
    assertEquals(first, persistent("ADAPTIVE_V2", 1).run());
    assertEquals(second, persistent("ADAPTIVE_SIDE_AWARE", 1).run());
    assertEquals(
        first.summary().get("exogenousPathSha256"), second.summary().get("exogenousPathSha256"));
    assertNotEquals(
        first.summary().get("exogenousPathSha256"),
        persistent("ADAPTIVE_V2", -1).run().summary().get("exogenousPathSha256"));
  }

  @Test
  void finishedRunReportsRetainedIdentityAndPendingLabelCounts() {
    var summary = persistent("ADAPTIVE_V2", 1).runMetrics();
    assertTrue(((Number) summary.get("retainedOrderIds")).intValue() > 0);
    assertEquals(
        ((Number) summary.get("fills")).longValue(),
        ((Number) summary.get("retainedExecutionIds")).longValue());
    assertEquals(0, ((Number) summary.get("pendingEconomicLabels")).intValue());
    assertTrue(((Number) summary.get("retainedAuditEvents")).intValue() <= 100);
  }

  @Test
  void stochasticCancellationExtremes() {
    var zero = new MarketModelOptions(MarketModel.PERSISTENT_V2, 0, 30, 8, 1, null);
    var one = new MarketModelOptions(MarketModel.PERSISTENT_V2, 1, 30, 8, 1, null);
    assertFalse(PersistentLiquidityPolicy.cancel(zero, 1, 2, "P1", 9998, Side.BUY, 10000));
    assertTrue(PersistentLiquidityPolicy.cancel(one, 1, 2, "P1", 9998, Side.BUY, 10000));
    assertTrue(PersistentLiquidityPolicy.cancel(zero, 1, 2, "P1", 9900, Side.BUY, 10000));
  }

  @Test
  void retainPartialOrderWithoutToppingUpAndCancelOmittedSide() {
    var config = new SimulationConfig(1, 10, "FIXED", "STABLE", 2, 0, 0, 30, true);
    var options = new StrategyOptions(true, true, true, false, true, true, true, false, true);
    var sim =
        new Simulator(config, OpponentConfig.defaults(), options, StrategyParameters.defaults());
    sim.deliver(new Simulator.Pending(0, 0, new QuoteIntent(9999L, 5, null, 0)));
    var before = sim.quoteOutcomes("r", "c").getFirst();
    sim.submit(Order.market("take", "T", Side.SELL, 2));
    sim.deliver(new Simulator.Pending(0, 0, new QuoteIntent(9999L, 5, null, 0)));
    assertEquals(1L, sim.metrics().get("retainedQuotes"));
    assertEquals(1, sim.quoteOutcomes("r", "c").size());
    assertEquals(before.orderId(), sim.quoteOutcomes("r", "c").getFirst().orderId());
    assertEquals(2, sim.quoteOutcomes("r", "c").getFirst().filledQuantity());
    sim.deliver(new Simulator.Pending(0, 0, QuoteIntent.EMPTY));
    assertEquals("CANCELLED", sim.quoteOutcomes("r", "c").getFirst().status());
    assertEquals(0, sim.stop().reservedCash());
  }
}
