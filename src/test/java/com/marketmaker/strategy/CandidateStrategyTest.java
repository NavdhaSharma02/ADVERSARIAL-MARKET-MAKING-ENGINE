package com.marketmaker.strategy;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class CandidateStrategyTest {
  private static PublicMarket market(
      double flow, boolean valid, long age, double buyAdverse, double sellAdverse) {
    return new PublicMarket(
        10,
        10000,
        9998,
        10002,
        2,
        0,
        .5,
        0,
        100,
        100,
        1,
        0,
        20000,
        valid,
        age,
        42,
        flow,
        buyAdverse,
        sellAdverse);
  }

  @Test
  void candidateADefendsTheSideExposedToAggression() {
    var strategy =
        new AdaptiveV2Strategy(
            AdaptiveV2Parameters.defaults(),
            StrategyOptions.defaultsFor("ADAPTIVE_V2", true),
            1,
            1,
            1);
    assertEquals(
        new QuoteIntent(9997L, 5, 10007L, 3), strategy.quote(market(1, true, 0, 0, 0), 50, 1000));
    assertEquals(
        new QuoteIntent(9993L, 3, 10003L, 5), strategy.quote(market(-1, true, 0, 0, 0), 50, 1000));
    assertEquals(QuoteIntent.EMPTY, strategy.quote(market(1, false, 0, 0, 0), 50, 1000));
    assertEquals(QuoteIntent.EMPTY, strategy.quote(market(1, true, 1, 0, 0), 50, 1000));
    assertNull(strategy.quote(market(1, true, 0, 0, 0), 0, 1000).askPrice());
    assertNull(strategy.quote(market(1, true, 0, 0, 0), 200, 1000).bidPrice());
    assertEquals(
        "NO_SELL_INVENTORY", strategy.decide(market(1, true, 0, 0, 0), 0, 1000).askReason());
    assertEquals(
        "INVENTORY_LIMIT", strategy.decide(market(1, true, 0, 0, 0), 200, 1000).bidReason());
    assertEquals(
        "INVALID_OR_STALE_REFERENCE",
        strategy.decide(market(1, false, 0, 0, 0), 50, 1000).bidReason());
    var tightLimit =
        new AdaptiveV2Strategy(
            new AdaptiveV2Parameters(.5, 0, .12, 1, .2, 8, 2, 2, 5),
            StrategyOptions.defaultsFor("ADAPTIVE_V2", true),
            1,
            1,
            1);
    assertEquals(
        "MAXIMUM_SPREAD_EXCEEDED",
        tightLimit.decide(market(1, true, 0, 0, 0), 50, 1000).askReason());
    var ticksAndLots =
        new AdaptiveV2Strategy(
            AdaptiveV2Parameters.defaults(),
            StrategyOptions.defaultsFor("ADAPTIVE_V2", true),
            1,
            2,
            2);
    assertEquals(
        new QuoteIntent(9996L, 4, 10008L, 2),
        ticksAndLots.quote(market(1, true, 0, 0, 0), 50, 1000));
  }

  @Test
  void symmetricDefenseAppliesTheObservedFlowRiskToBothSides() {
    var options =
        new StrategyOptions(true, true, true, false, true, false, true, false, true, 15, true);
    var strategy = new AdaptiveV2Strategy(AdaptiveV2Parameters.defaults(), options, 1, 1, 1);
    assertEquals(
        new QuoteIntent(9993L, 3, 10007L, 3), strategy.quote(market(1, true, 0, 0, 0), 50, 1000));
    assertEquals(
        strategy.quote(market(1, true, 0, 0, 0), 50, 1000),
        strategy.quote(market(-1, true, 0, 0, 0), 50, 1000));
  }

  @Test
  void candidateBAddsOnlyTheCorrespondingEmpiricalSpread() {
    var options = StrategyOptions.defaultsFor("ADAPTIVE_SIDE_AWARE", true);
    var strategy =
        new AdaptiveSideAwareStrategy(
            StrategyParameters.defaults(),
            options,
            3,
            1,
            1,
            AdaptiveSideAwareStrategy.Thresholds.defaults());
    // Deep enough touch for a .1-cent depth buffer, making outward rounding observable.
    assertEquals(
        new QuoteIntent(9994L, 3, 10004L, 5), strategy.quote(market(0, true, 0, 2, 0), 50, 1000));
    assertEquals(
        new QuoteIntent(9996L, 5, 10006L, 3), strategy.quote(market(0, true, 0, 0, 2), 50, 1000));
    assertEquals(5, strategy.quantity(5, 1.99));
    assertEquals(3, strategy.quantity(5, 2));
    assertEquals(1, strategy.quantity(5, 4));
    assertEquals(1, strategy.quantity(2, 2));
  }
}
