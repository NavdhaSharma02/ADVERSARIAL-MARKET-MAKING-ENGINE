package com.marketmaker.simulation;

import static org.junit.jupiter.api.Assertions.*;

import com.marketmaker.adversarial.OpponentConfig;
import com.marketmaker.analytics.AttributionSnapshot;
import com.marketmaker.domain.Order;
import com.marketmaker.domain.Side;
import com.marketmaker.strategy.*;
import java.util.ArrayList;
import org.junit.jupiter.api.Test;

class ArrivalAndReferenceTest {
  private static Simulator simulator(int latency, MarketMakingStrategy strategy) {
    return new Simulator(
        new SimulationConfig(42, 10, "FIXED", "STABLE", latency, 1, 0, 1000, true),
        OpponentConfig.defaults(),
        StrategyOptions.defaults(true),
        StrategyParameters.defaults(),
        strategy);
  }

  @Test
  void delayedArrivalChangesTouchBeforeNextDecision() {
    var seen = new ArrayList<PublicMarket>();
    var simulator =
        simulator(
            4,
            (market, inventory, remaining) -> {
              seen.add(market);
              return new Quote(9999, 10003, 1);
            });
    for (int i = 0; i < 5; i++) simulator.step();
    assertEquals(2, seen.size());
    assertEquals(9998, seen.getFirst().bestBid());
    var afterArrival = seen.getLast();
    assertEquals(5, afterArrival.time());
    assertEquals(9999, afterArrival.bestBid());
    assertEquals(10002, afterArrival.bestAsk());
    assertEquals(20001, afterArrival.referenceMid2());
    assertTrue(afterArrival.referenceValid());
    assertEquals(0, afterArrival.referenceAgeSteps());
    assertTrue(afterArrival.referenceSequence() > seen.getFirst().referenceSequence());
    assertEquals(Math.pow(.94, 2), afterArrival.volatility(), 1e-12);
  }

  @Test
  void multiFillSubmissionSharesOnePreMatchReference() {
    var simulator = simulator(4, Strategies.create("FIXED", true));
    simulator.admit(Side.BUY, 10001, 2, 0);
    simulator.admit(Side.BUY, 10000, 3, 0);
    var execution = simulator.submit(Order.market("fixture-sell", "T", Side.SELL, 5));
    var fills = simulator.recentEconomicFills();
    assertEquals(
        execution.executions().stream().map(e -> e.id()).toList(),
        fills.stream().map(f -> f.executionId()).toList());
    assertEquals(2, fills.size());
    assertEquals(20003, fills.getFirst().reference().doubledCents());
    assertEquals(fills.getFirst().reference(), fills.getLast().reference());
    assertEquals(fills.getFirst().imbalance(), fills.getLast().imbalance());
    assertEquals(3, fills.getFirst().fee());
    assertEquals(3, fills.getLast().fee());
    simulator.stop();
    var result = (AttributionSnapshot) simulator.metrics().get("publicAttribution");
    assertEquals(11, result.executionEdge2());
    assertEquals(0, result.residual2());
  }

  @Test
  void oneSidedBookRejectsDelayedIntentWithoutReservations() {
    var simulator = simulator(4, Strategies.create("FIXED", true));
    simulator.step();
    simulator.submit(Order.market("clear-bids", "T", Side.SELL, 20000));
    simulator.deliver(new Simulator.Pending(1, 0, new QuoteIntent(9999L, 1, 10003L, 1)));
    var snapshot = simulator.stop();
    assertEquals(0, snapshot.reservedCash());
    assertEquals(0, snapshot.reservedInventory());
    assertEquals(2, snapshot.rejections());
    assertTrue(
        snapshot.events().stream()
            .anyMatch(e -> e.message().contains("INVALID_ARRIVAL_REFERENCE")));
  }
}
