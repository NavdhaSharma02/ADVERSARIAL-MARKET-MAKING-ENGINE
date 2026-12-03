package com.marketmaker.accounting;

import static org.junit.jupiter.api.Assertions.*;

import com.marketmaker.domain.*;
import org.junit.jupiter.api.Test;

class LedgerTest {
  @Test
  void exactReconciliationWithPartialAverageCostAndFees() {
    var l = new Ledger(10000, 3, 101);
    l.apply(new Ledger.Fill("buy", Side.BUY, 102, 2, 1));
    assertEquals(507, l.costBasis());
    l.apply(new Ledger.Fill("sell", Side.SELL, 110, 2, 1));
    assertEquals(4, l.inventory() + 1);
    assertEquals(305, l.costBasis());
    assertEquals(18, l.realizedPnl());
    assertEquals(2, l.fees());
    l.verify(107);
    l.apply(new Ledger.Fill("close", Side.SELL, 110, 3, 1));
    assertEquals(0, l.costBasis());
    assertEquals(43, l.realizedPnl());
    l.verify(110);
  }

  @Test
  void idempotencyAndConflictingId() {
    var l = new Ledger(1000, 0, 100);
    var f = new Ledger.Fill("one", Side.BUY, 100, 2, 1);
    assertTrue(l.apply(f));
    assertFalse(l.apply(f));
    assertEquals(799, l.cash());
    assertThrows(
        IllegalArgumentException.class, () -> l.apply(new Ledger.Fill("one", Side.BUY, 101, 2, 1)));
    assertEquals(799, l.cash());
    l.verify(100);
  }

  @Test
  void failureLeavesLedgerUntouched() {
    var l = new Ledger(100, 0, 100);
    assertThrows(
        IllegalArgumentException.class,
        () -> l.apply(new Ledger.Fill("short", Side.SELL, 100, 1, 1)));
    assertThrows(
        IllegalArgumentException.class,
        () -> l.apply(new Ledger.Fill("over", Side.BUY, 100, 2, 1)));
    assertEquals(100, l.cash());
    assertEquals(0, l.executionCount());
    l.verify(100);
  }
}
