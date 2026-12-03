package com.marketmaker.execution;

import static org.junit.jupiter.api.Assertions.*;

import com.marketmaker.accounting.Ledger;
import com.marketmaker.domain.*;
import com.marketmaker.risk.RiskManager;
import org.junit.jupiter.api.Test;

class FillProcessorTest {
  @Test
  void duplicatedExecutionReleasesReservationOnlyOnce() {
    var ledger = new Ledger(1000, 0, 100);
    var risk = new RiskManager(RiskManager.Limits.defaults(), 1, ledger.initialEquity());
    assertTrue(risk.reserve(Order.limit("m", "MM", Side.BUY, 100, 5, 100), ledger, 100, 0, 0));
    var p = new FillProcessor("MM", ledger, risk, 1);
    var e = new Execution("fill", 1, "m", "x", "MM", "X", Side.SELL, 100, 2);
    assertEquals(Side.BUY, p.apply(e).orElseThrow());
    assertTrue(p.apply(e).isEmpty());
    assertEquals(303, risk.reservedCash());
    assertEquals(2, ledger.inventory());
    assertEquals(799, ledger.cash());
    ledger.verify(100);
    assertThrows(
        IllegalArgumentException.class,
        () -> p.apply(new Execution("fill", 1, "m", "x", "MM", "X", Side.SELL, 101, 2)));
    assertEquals(799, ledger.cash());
  }

  @Test
  void invalidFillFailsBeforeAccountingMutation() {
    var ledger = new Ledger(1000, 0, 100);
    var risk = new RiskManager(RiskManager.Limits.defaults(), 0, ledger.initialEquity());
    risk.reserve(Order.limit("m", "MM", Side.BUY, 100, 2, 100), ledger, 100, 0, 0);
    var p = new FillProcessor("MM", ledger, risk, 0);
    assertThrows(
        IllegalStateException.class,
        () -> p.apply(new Execution("f", 1, "m", "x", "MM", "X", Side.SELL, 101, 1)));
    assertEquals(1000, ledger.cash());
    assertEquals(200, risk.reservedCash());
  }
}
