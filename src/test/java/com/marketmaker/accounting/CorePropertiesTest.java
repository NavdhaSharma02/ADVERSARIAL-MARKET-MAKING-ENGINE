package com.marketmaker.accounting;

import static org.junit.jupiter.api.Assertions.*;

import com.marketmaker.domain.*;
import com.marketmaker.orderbook.OrderBook;
import net.jqwik.api.*;
import net.jqwik.api.constraints.*;

class CorePropertiesTest {
  @Property(tries = 300, seed = "20261204")
  void roundTripReconciles(
      @ForAll @IntRange(min = 1, max = 100000) int price,
      @ForAll @IntRange(min = 1, max = 1000) int qty,
      @ForAll @IntRange(min = 1, max = 100000) int sellPrice,
      @ForAll @IntRange(min = 0, max = 100) int fee) {
    var l = new Ledger(200000000, 0, price);
    var buy = new Ledger.Fill("buy", Side.BUY, price, qty, fee);
    l.apply(buy);
    l.apply(buy);
    l.verify(price);
    int part = Math.max(1, qty / 2);
    l.apply(new Ledger.Fill("part", Side.SELL, sellPrice, part, fee));
    l.verify(sellPrice);
    if (qty > part) l.apply(new Ledger.Fill("rest", Side.SELL, sellPrice, qty - part, fee));
    l.verify(price);
    assertEquals(0, l.costBasis());
    assertEquals(0, l.inventory());
    assertEquals((long) (sellPrice - price) * qty, l.realizedPnl());
  }

  @Property(tries = 250, seed = "20261205")
  void matchingConservesAndFifo(
      @ForAll @IntRange(min = 1, max = 1000) int q1,
      @ForAll @IntRange(min = 1, max = 1000) int q2,
      @ForAll @IntRange(min = 1, max = 3000) int take) {
    var b = new OrderBook();
    b.submit(Order.limit("a", "A", Side.SELL, 100, q1, 100), 0);
    b.submit(Order.limit("b", "B", Side.SELL, 100, q2, 100), 0);
    var r = b.submit(Order.market("m", "T", Side.BUY, take), 1);
    long filled = r.executions().stream().mapToLong(Execution::quantity).sum();
    assertEquals(Math.min(take, q1 + q2), filled);
    assertEquals(
        q1 + q2 - filled, b.orders().stream().mapToLong(OrderBook.Resting::remaining).sum());
    assertEquals(take - filled, r.remaining());
    assertEquals("a", r.executions().getFirst().makerOrderId());
    b.verify();
  }

  @Property(tries = 40, seed = "20261206")
  void seededSimulationAlwaysReconciles(
      @ForAll long seed, @ForAll @IntRange(min = 0, max = 20) int latency) {
    var s =
        new com.marketmaker.simulation.Simulator(
            new com.marketmaker.simulation.SimulationConfig(
                seed, 80, "ADAPTIVE", "MIXED", latency, 10, 15, 3, true));
    s.run();
    var snap = s.snapshot();
    assertEquals(snap.equity() - 1500000, snap.realizedPnl() + snap.unrealizedPnl() - snap.fees());
  }
}
