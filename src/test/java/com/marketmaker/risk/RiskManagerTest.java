package com.marketmaker.risk;

import static org.junit.jupiter.api.Assertions.*;

import com.marketmaker.accounting.Ledger;
import com.marketmaker.domain.*;
import org.junit.jupiter.api.Test;

class RiskManagerTest {
  private Order buy(String id, long qty) {
    return Order.limit(id, "MM", Side.BUY, 100, qty, 100);
  }

  @Test
  void aggregateCashReservationIncludesPerUnitFeeCeiling() {
    var l = new Ledger(504, 5, 100);
    var r = new RiskManager(RiskManager.Limits.defaults(), 1, l.initialEquity());
    assertFalse(r.reserve(buy("a", 5), l, 100, 0, 0));
    assertTrue(r.reserve(buy("b", 4), l, 100, 0, 0));
    assertEquals(404, r.reservedCash());
    assertFalse(r.reserve(buy("c", 1), l, 100, 0, 0));
    r.release("b");
    assertEquals(0, r.reservedCash());
  }

  @Test
  void noDoubleSellAndPartialRelease() {
    var l = new Ledger(1000, 5, 100);
    var r = new RiskManager(RiskManager.Limits.defaults(), 1, l.initialEquity());
    assertTrue(r.reserve(Order.limit("s", "MM", Side.SELL, 100, 4, 100), l, 100, 0, 0));
    assertFalse(r.reserve(Order.limit("s2", "MM", Side.SELL, 100, 2, 100), l, 100, 0, 0));
    r.filled("s", 2);
    assertEquals(2, r.reservedInventory());
    assertThrows(IllegalStateException.class, () -> r.filled("s", 3));
  }

  @Test
  void staleRateLimitAndLatchedCircuit() {
    var l = new Ledger(1000, 10, 100);
    var limits = new RiskManager.Limits(100, 20, 8, 1, 10, 2, .1, .1);
    var r = new RiskManager(limits, 0, l.initialEquity());
    assertFalse(r.reserve(buy("stale", 1), l, 100, 0, 3));
    assertEquals("STALE_DATA", r.status());
    assertTrue(r.reserve(buy("a", 1), l, 100, 3, 3));
    r.release("a");
    assertFalse(r.reserve(buy("b", 1), l, 100, 3, 3));
    assertEquals("RATE_LIMIT", r.status());
    r.update(l, 70);
    assertTrue(r.halted());
    r.update(l, 100);
    assertTrue(r.halted());
    assertFalse(r.reserve(buy("c", 1), l, 100, 20, 20));
  }

  @Test
  void worstCaseBuyInventoryAndOrderSize() {
    var l = new Ledger(100000, 195, 100);
    var r = new RiskManager(RiskManager.Limits.defaults(), 0, l.initialEquity());
    assertTrue(r.reserve(buy("a", 5), l, 100, 0, 0));
    assertFalse(r.reserve(buy("b", 1), l, 100, 0, 0));
    assertFalse(r.reserve(buy("big", 21), l, 100, 0, 0));
  }

  @org.junit.jupiter.api.Test
  void explicitNotionalCapsIncludeOutstandingOrders() {
    var l = new com.marketmaker.accounting.Ledger(100000, 10, 100);
    var limits = new RiskManager.Limits(200, 20, 8, 30, 20, 50, .15, .08, 1500, 2500);
    var r = new RiskManager(limits, 0, l.initialEquity());
    org.junit.jupiter.api.Assertions.assertTrue(
        r.reserve(
            com.marketmaker.domain.Order.limit(
                "a", "MM", com.marketmaker.domain.Side.BUY, 100, 10, 100),
            l,
            100,
            0,
            0));
    org.junit.jupiter.api.Assertions.assertFalse(
        r.reserve(
            com.marketmaker.domain.Order.limit(
                "b", "MM", com.marketmaker.domain.Side.BUY, 100, 10, 100),
            l,
            100,
            0,
            0));
    org.junit.jupiter.api.Assertions.assertEquals("OUTSTANDING_NOTIONAL", r.status());
    r.release("a");
    var position =
        new RiskManager(
            new RiskManager.Limits(200, 20, 8, 30, 20, 50, .15, .08, 100000, 1500),
            0,
            l.initialEquity());
    org.junit.jupiter.api.Assertions.assertFalse(
        position.reserve(
            com.marketmaker.domain.Order.limit(
                "c", "MM", com.marketmaker.domain.Side.BUY, 100, 10, 100),
            l,
            100,
            0,
            0));
    org.junit.jupiter.api.Assertions.assertEquals("POSITION_NOTIONAL", position.status());
  }

  @org.junit.jupiter.api.Test
  void unrepresentablePassiveSellSettlementIsRejectedBeforeMatching() {
    var l = new com.marketmaker.accounting.Ledger(Long.MAX_VALUE - 100, 1, 100);
    var r = new RiskManager(RiskManager.Limits.defaults(), 0, l.initialEquity());
    var sell =
        com.marketmaker.domain.Order.limit(
            "s", "MM", com.marketmaker.domain.Side.SELL, 101, 1, 100);
    org.junit.jupiter.api.Assertions.assertFalse(r.reserve(sell, l, 100, 0, 0));
    org.junit.jupiter.api.Assertions.assertEquals("OVERFLOW", r.status());
    org.junit.jupiter.api.Assertions.assertEquals(0, r.reservedInventory());
    org.junit.jupiter.api.Assertions.assertEquals(1, l.inventory());
  }

  @Test
  void markedNotionalCanBreachWithoutNewOrderAndBuyIsRejected() {
    var ledger = new Ledger(10000, 10, 100);
    var risk =
        new RiskManager(
            new RiskManager.Limits(200, 20, 8, 30, 20, 50, .15, .08, 10000, 1000),
            0,
            ledger.initialEquity());
    assertEquals(1000, risk.worstCasePositionNotional(ledger, 100));
    assertEquals(1100, risk.worstCasePositionNotional(ledger, 110));
    assertFalse(risk.reserve(Order.limit("b", "MM", Side.BUY, 110, 1, 20), ledger, 110, 1, 1));
    assertEquals("POSITION_NOTIONAL", risk.status());
    assertTrue(risk.reserve(Order.limit("s", "MM", Side.SELL, 110, 1, 20), ledger, 110, 1, 1));
  }
}
