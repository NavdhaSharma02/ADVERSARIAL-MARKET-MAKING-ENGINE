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
    assertThrows(
        IllegalArgumentException.class, () -> b.submit(limit("b", "same", Side.BUY, 99, 1), 2));
    b.cancel("a", "same");
    assertThrows(
        IllegalArgumentException.class, () -> b.submit(limit("a", "same", Side.SELL, 100, 2), 2));
    b.verify();
  }

  @Test
  void amendLosesPriorityAndInvalidAmendIsAtomic() {
    var b = new OrderBook();
    b.submit(limit("a", "one", Side.SELL, 100, 2), 0);
    b.submit(limit("b", "two", Side.SELL, 100, 2), 0);
    assertThrows(
        IllegalArgumentException.class,
        () -> b.amend("a", "one", limit("b", "one", Side.SELL, 100, 1), 1));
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
        2,
        b.orders().stream()
            .filter(o -> o.order().id().equals("m"))
            .findFirst()
            .orElseThrow()
            .remaining());
    b.verify();
  }

  @Test
  void expiryAndCheckedArithmetic() {
    var b = new OrderBook();
    b.submit(Order.limit("a", "one", Side.BUY, 100, 1, 2), 0);
    assertEquals(java.util.List.of("a"), b.expire(2));
    assertTrue(b.orders().isEmpty());
    assertThrows(
        ArithmeticException.class, () -> limit("overflow", "one", Side.BUY, Long.MAX_VALUE, 2));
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

  @org.junit.jupiter.api.Test
  void configurableTickLotRejectBeforeMutation() {
    var b = new OrderBook(5, 10);
    org.junit.jupiter.api.Assertions.assertThrows(
        IllegalArgumentException.class,
        () -> b.submit(Order.limit("bad", "A", Side.BUY, 101, 10, 100), 0));
    org.junit.jupiter.api.Assertions.assertThrows(
        IllegalArgumentException.class,
        () -> b.submit(Order.limit("lot", "A", Side.BUY, 100, 11, 100), 0));
    b.submit(Order.limit("bad", "A", Side.BUY, 100, 10, 100), 0);
    org.junit.jupiter.api.Assertions.assertEquals(100, b.best(Side.BUY));
    org.junit.jupiter.api.Assertions.assertThrows(
        IllegalArgumentException.class,
        () -> b.amend("bad", "A", Order.limit("new", "A", Side.BUY, 101, 10, 100), 0));
    org.junit.jupiter.api.Assertions.assertEquals(100, b.best(Side.BUY));
    b.verify();
  }

  @org.junit.jupiter.api.Test
  void aggregateQuantityOverflowRejectsWithoutMutation() {
    var b = new OrderBook();
    b.submit(Order.limit("a", "A", Side.BUY, 1, Long.MAX_VALUE, 100), 0);
    org.junit.jupiter.api.Assertions.assertThrows(
        ArithmeticException.class, () -> b.submit(Order.limit("b", "B", Side.BUY, 1, 1, 100), 0));
    org.junit.jupiter.api.Assertions.assertEquals(
        Long.MAX_VALUE, b.depth(Side.BUY, 1).getFirst().quantity());
    b.verify();
  }

  @org.junit.jupiter.api.Test
  void stpAfterAnotherOwnerFillCancelsOnlyIncomingRemainder() {
    var b = new OrderBook();
    b.submit(Order.limit("other", "OTHER", Side.SELL, 100, 2, 100), 0);
    b.submit(Order.limit("self", "MM", Side.SELL, 101, 2, 100), 0);
    var r = b.submit(Order.limit("buy", "MM", Side.BUY, 102, 5, 100), 1);
    org.junit.jupiter.api.Assertions.assertEquals("SELF_TRADE_PREVENTED", r.status());
    org.junit.jupiter.api.Assertions.assertEquals(1, r.executions().size());
    org.junit.jupiter.api.Assertions.assertEquals(2, r.executions().getFirst().quantity());
    org.junit.jupiter.api.Assertions.assertEquals(3, r.remaining());
    org.junit.jupiter.api.Assertions.assertEquals("self", b.orders().getFirst().order().id());
    b.verify();
  }

  @org.junit.jupiter.api.Test
  void backwardsTimeCannotConsumeIdOrCancelAnOrder() {
    var b = new OrderBook();
    b.submit(Order.limit("a", "A", Side.BUY, 100, 1, 100), 10);
    org.junit.jupiter.api.Assertions.assertThrows(
        IllegalArgumentException.class,
        () -> b.submit(Order.limit("b", "B", Side.SELL, 101, 1, 100), 9));
    org.junit.jupiter.api.Assertions.assertThrows(
        IllegalArgumentException.class,
        () -> b.amend("a", "A", Order.limit("c", "A", Side.BUY, 100, 1, 100), 9));
    org.junit.jupiter.api.Assertions.assertEquals("a", b.orders().getFirst().order().id());
    b.submit(Order.limit("b", "B", Side.SELL, 101, 1, 100), 10);
    b.verify();
  }

  @Test
  void expiredReplacementLeavesOriginalIntact() {
    var book = new OrderBook();
    book.submit(Order.limit("original", "M", Side.BUY, 100, 1, 20), 1);
    assertThrows(
        IllegalArgumentException.class,
        () -> book.amend("original", "M", Order.limit("replacement", "M", Side.BUY, 101, 1, 5), 5));
    assertEquals(100, book.best(Side.BUY));
    assertEquals("original", book.orders().getFirst().order().id());
  }

  @Test
  void expiredOriginalCannotBeAmended() {
    var book = new OrderBook();
    book.submit(Order.limit("original", "M", Side.BUY, 100, 1, 5), 1);
    assertThrows(
        IllegalArgumentException.class,
        () ->
            book.amend("original", "M", Order.limit("replacement", "M", Side.BUY, 101, 1, 20), 5));
    assertEquals(java.util.List.of("original"), book.expire(5));
  }
}
