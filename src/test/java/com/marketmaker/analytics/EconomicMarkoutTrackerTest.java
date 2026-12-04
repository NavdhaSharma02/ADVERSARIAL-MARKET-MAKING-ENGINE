package com.marketmaker.analytics;

import static com.marketmaker.analytics.EconomicMarkoutTracker.Censoring.*;
import static org.junit.jupiter.api.Assertions.*;

import com.marketmaker.domain.Side;
import com.marketmaker.simulation.ReferencePrice;
import java.util.ArrayList;
import org.junit.jupiter.api.Test;

class EconomicMarkoutTrackerTest {
  private static ReferencePrice reference(long price2, long step, boolean valid) {
    return new ReferencePrice(
        price2, step, step + 1, valid, valid ? "PUBLIC_TOUCH" : "CARRIED_FORWARD");
  }

  @Test
  void onlyExactEligibleHorizonsReachLearner() {
    var tracker = new EconomicMarkoutTracker(1, 5);
    var labels = new ArrayList<EconomicMarkoutTracker.Outcome>();
    tracker.fill(
        new EconomicMarkoutTracker.Fill(
            "invalid", 1, Side.BUY, 9999, 3, 1, reference(19999, 0, false), .2));
    tracker.fill(
        new EconomicMarkoutTracker.Fill(
            "eligible", 1, Side.BUY, 9999, 3, 1, reference(19999, 1, true), .2));
    tracker.completeStep(2, reference(20001, 2, true), labels::add);
    assertEquals(1, labels.size());
    var label = labels.getFirst();
    assertEquals("eligible", label.fill().executionId());
    assertEquals(6, label.selection2());
    assertEquals(9, label.gross2());
    assertEquals(7, label.net2());
    tracker.finish();
    var longBuy =
        tracker.summary().stream()
            .filter(c -> c.side() == Side.BUY && c.horizon() == 5)
            .findFirst()
            .orElseThrow();
    assertEquals(1L, longBuy.censored().get(INVALID_FILL_REFERENCE));
    assertEquals(1L, longBuy.censored().get(TERMINAL_CENSORING));
  }

  @Test
  void invalidAndMissedHorizonsCannotUseLaterValidObservations() {
    var tracker = new EconomicMarkoutTracker(1);
    var labels = new ArrayList<EconomicMarkoutTracker.Outcome>();
    tracker.fill(
        new EconomicMarkoutTracker.Fill(
            "invalid", 1, Side.SELL, 10000, 2, 1, reference(19999, 1, true), -.2));
    tracker.completeStep(2, reference(19999, 1, false), labels::add);
    tracker.fill(
        new EconomicMarkoutTracker.Fill(
            "missed", 3, Side.SELL, 10000, 2, 1, reference(19999, 3, true), -.2));
    tracker.completeStep(5, reference(20003, 5, true), labels::add);
    tracker.finish();
    assertTrue(labels.isEmpty());
    var sell =
        tracker.summary().stream().filter(c -> c.side() == Side.SELL).findFirst().orElseThrow();
    assertEquals(2L, sell.censored().get(INVALID_HORIZON_REFERENCE));
  }
}
