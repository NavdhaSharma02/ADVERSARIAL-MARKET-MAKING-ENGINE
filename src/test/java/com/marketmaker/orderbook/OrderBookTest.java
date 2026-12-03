package com.marketmaker.orderbook;
import static org.junit.jupiter.api.Assertions.*;

import com.marketmaker.domain.*;
import org.junit.jupiter.api.Test;
class OrderBookTest {
  private Order limit(String id, String owner, Side s, long p, long q) {
    return Order.limit(id, owner, s, p, q, 100);
  }
  @Test
  void fifoPartialAndMakerPrice() {
    var b = new OrderBook();
    b.submit(limit("a", "one", Side.SELL, 101, 3), 0);
    b.submit(limit("b", "two", Side.SELL, 101, 4), 0);
    b.submit(limit("c", "three", Side.SELL, 102, 2), 0);
    var result = b.submit(limit("take", "buyer", Side.BUY, 103, 5), 1);
    assertEquals(2, result.executions().size());
    assertEquals("a", result.executions().get(0).makerOrderId());
    assertEquals(3, result.executions().get(0).quantity());
    assertEquals(101, result.executions().get(1).price());
    assertEquals(2, b.orders().get(0).remaining());
    b.verify();
  }
  @Test
  void marketRemainderDoesNotRestAndCancelRequiresOwner() {
    var b = new OrderBook();
    b.submit(limit("a", "one", Side.SELL, 100, 2), 0);
    assertFalse(b.cancel("a", "other"));
    var r = b.submit(Order.market("m", "buyer", Side.BUY, 10), 1);
    assertEquals(8, r.remaining());
    assertEquals("CANCELED_REMAINDER", r.status());
    assertTrue(b.orders().isEmpty());
    b.verify();
  }
  @Test
  void stpCancelsIncomingRemainderAndIdsNeverReuse() {
    var b = new OrderBook();
    b.submit(limit("a", "same", Side.SELL, 100, 2), 0);
    var r = b.submit(limit("b", "same", Side.BUY, 101, 3), 1);
    assertTrue(r.executions().isEmpty());
    assertEquals("SELF_TRADE_PREVENTED", r.status());
    assertEquals(1, b.orders().size());
    assertThrows(IllegalArgumentException.class, () -> b.submit(limit("b", "same", Side.BUY, 99, 1), 2));
    b.cancel("a", "same");
    assertThrows(IllegalArgumentException.class, () -> b.submit(limit("a", "same", Side.SELL, 100, 2), 2));
    b.verify();
  }
  @Test
  void amendLosesPriorityAndInvalidAmendIsAtomic() {
    var b = new OrderBook();
    b.submit(limit("a", "one", Side.SELL, 100, 2), 0);
    b.submit(limit("b", "two", Side.SELL, 100, 2), 0);
    assertThrows(
        IllegalArgumentException.class, () -> b.amend("a", "one", limit("b", "one", Side.SELL, 100, 1), 1));
    assertEquals("a", b.orders().get(0).order().id());
    b.amend("a", "one", limit("a2", "one", Side.SELL, 100, 1), 1);
    var r = b.submit(Order.market("m", "three", Side.BUY, 1), 2);
    assertEquals("b", r.executions().get(0).makerOrderId());
    b.verify();
  }
  @Test
  void competingMakerSharesActualFiniteFifoQueue() {
    var b = new com.marketmaker.matching.MatchingEngine();
    b.submit(limit("c", "COMPETITOR", Side.SELL, 101, 3), 0);
    b.submit(limit("m", "MM", Side.SELL, 101, 3), 0);
    b.submit(limit("cb", "COMPETITOR", Side.BUY, 99, 3), 0);
    var result = b.submit(Order.market("take", "FLOW", Side.BUY, 4), 1);
    assertEquals("COMPETITOR", result.executions().getFirst().makerOwner());
    assertEquals(3, result.executions().getFirst().quantity());
    assertEquals("MM", result.executions().getLast().makerOwner());
    assertEquals(
        2, b.orders().stream().filter(o -> o.order().id().equals("m")).findFirst().orElseThrow().remaining());
    b.verify();
  }
  @Test
  void expiryAndCheckedArithmetic() {
    var b = new OrderBook();
    b.submit(Order.limit("a", "one", Side.BUY, 100, 1, 2), 0);
    assertEquals(java.util.List.of("a"), b.expire(2));
    assertTrue(b.orders().isEmpty());
    assertThrows(ArithmeticException.class, () -> limit("overflow", "one", Side.BUY, Long.MAX_VALUE, 2));
    assertThrows(IllegalArgumentException.class, () -> limit("zero", "one", Side.BUY, 100, 0));
  }
  @Test
  void crossingMultipleLevelsConservesQuantity() {
    var b = new OrderBook();
    b.submit(limit("a", "one", Side.SELL, 100, 2), 0);
    b.submit(limit("b", "two", Side.SELL, 101, 4), 0);
    var r = b.submit(limit("c", "three", Side.BUY, 100, 5), 1);
    assertEquals(2, r.executions().stream().mapToLong(Execution::quantity).sum());
    assertEquals(3, r.remaining());
    assertEquals(100, b.best(Side.BUY));
    assertEquals(101, b.best(Side.SELL));
    b.verify();
  }
}
