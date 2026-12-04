package com.marketmaker.analytics;

import static org.junit.jupiter.api.Assertions.*;

import com.marketmaker.domain.Side;
import org.junit.jupiter.api.Test;

class PnlAttributionTrackerTest {
  @Test
  void profitableRoundTrip() {
    var tracker = new PnlAttributionTracker(100000, 0, 200);
    tracker.onFill("buy", Side.BUY, 98, 10, 1);
    tracker.onReferenceChange(202);
    tracker.onFill("sell", Side.SELL, 103, 10, 1);
    assertEquals(80, tracker.snapshot().executionEdge2());
    assertEquals(20, tracker.snapshot().inventoryRevaluation2());
    assertEquals(4, tracker.snapshot().fees2());
    assertEquals(96, tracker.snapshot().netPnl2());
    tracker.verify(100048, 0);
  }

  @Test
  void adverseSelectionOffsetsPositiveExecutionEdge() {
    var tracker = new PnlAttributionTracker(100000, 0, 200);
    tracker.onFill("buy", Side.BUY, 98, 10, 1);
    tracker.onReferenceChange(188);
    assertEquals(40, tracker.snapshot().executionEdge2());
    assertEquals(-120, tracker.snapshot().inventoryRevaluation2());
    assertEquals(-82, tracker.snapshot().netPnl2());
    tracker.verify(99019, 10);
  }

  @Test
  void separatesFundedAndActiveCarryWithTerminalInventory() {
    var tracker = new PnlAttributionTracker(10000, 5, 200);
    tracker.onFill("buy", Side.BUY, 99, 3, 1);
    tracker.onReferenceChange(208);
    tracker.onFill("sell", Side.SELL, 106, 2, 1);
    tracker.onReferenceChange(204);
    tracker.verify(9913, 6);
    assertEquals(14, tracker.snapshot().executionEdge2());
    assertEquals(40, tracker.snapshot().inventoryRevaluation2());
    assertEquals(20, tracker.snapshot().fundedInventoryCarry2());
    assertEquals(20, tracker.snapshot().activeInventoryCarry2());
    assertEquals(30, tracker.snapshot().excessVsFundedHold2());
    assertEquals(50, tracker.snapshot().netPnl2());
  }

  @Test
  void retainsHalfCentsAndDeduplicatesAcrossReferenceChanges() {
    var tracker = new PnlAttributionTracker(100000, 0, 19999);
    tracker.onFill("buy", Side.BUY, 9999, 3, 0);
    assertEquals(3, tracker.snapshot().executionEdge2());
    assertEquals(3, tracker.snapshot().legacyEquityBridge2());
    tracker.onReferenceChange(20000);
    var saved = tracker.snapshot();
    tracker.onFill("buy", Side.BUY, 9999, 3, 0);
    assertThrows(IllegalArgumentException.class, () -> tracker.onFill("buy", Side.BUY, 9999, 2, 0));
    assertEquals(saved, tracker.snapshot());
  }

  @Test
  void overflowLeavesReferenceAndFinancialStateIntact() {
    var tracker = new PnlAttributionTracker(0, 4, 200);
    var saved = tracker.snapshot();
    assertThrows(ArithmeticException.class, () -> tracker.onReferenceChange(Long.MAX_VALUE));
    assertEquals(saved, tracker.snapshot());
  }
}
