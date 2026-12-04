package com.marketmaker.analytics;

import static org.junit.jupiter.api.Assertions.*;

import com.marketmaker.domain.Side;
import org.junit.jupiter.api.Test;

class AnalyticsTest {
  @Test
  void undefinedSharpeIsNullRatherThanFakeZero() {
    var stats = new OnlineStatistics();
    assertNull(stats.sharpe());
    stats.add(0);
    stats.add(0);
    assertNull(stats.sharpe());
    var varied = new OnlineStatistics();
    varied.add(1);
    varied.add(3);
    assertEquals(2.0, varied.sharpe(), 1e-12);
  }

  @Test
  void markoutMaturesOnlyAfterHorizonAndExcludesCensored() {
    var m = new MarkoutTracker(10);
    m.fill("a", 0, Side.BUY, 9998, 2, 2, 10000);
    m.mark(9, 9990);
    assertNull(m.summary().get("grossCentsPerUnit"));
    assertEquals(1, m.summary().get("censoredFills"));
    m.mark(10, 9990);
    assertEquals(-8.0, m.summary().get("grossCentsPerUnit"));
    assertEquals(-9.0, m.summary().get("netCentsPerUnit"));
    assertEquals(-10.0, m.summary().get("selectionCentsPerUnit"));
    m.fill("b", 11, Side.SELL, 10002, 1, 1, 10000);
    assertEquals(1L, m.summary().get("maturedFills"));
    assertEquals(1, m.summary().get("censoredFills"));
  }

  @Test
  void aPriceJumpWithoutDirectionalTradingDoesNotAloneBecomeToxic() {
    var t = new ToxicityMonitor();
    t.observe(10000, 100);
    var e = t.observe(11000, 100);
    assertEquals(0, e.signedFlow());
    assertEquals(0, e.score(), 1e-12);
    for (int i = 0; i < 20; i++) {
      t.trade(true, 10);
      e = t.observe(11001 + i, 100);
    }
    assertTrue(e.signedFlow() > .9);
    assertTrue(e.score() >= 0 && e.score() <= 1);
  }

  @Test
  void markoutUsesRecordedPreMatchHalfCentReference() {
    var tracker = new MarkoutTracker(10);
    tracker.fillExact("first", 1, Side.BUY, 9999, 2, 1, 19999);
    tracker.fillExact("second", 1, Side.BUY, 9998, 1, 1, 19999);
    tracker.markExact(11, 19997);
    assertEquals(2, tracker.recent().size());
    assertEquals(-1.0, tracker.recent().getFirst().selection(), 0.0);
    assertEquals(-1.0, tracker.recent().getLast().selection(), 0.0);
    assertEquals(-1.0, tracker.recent().getFirst().net(), 0.0);
    assertEquals(-0.5, tracker.recent().getLast().net(), 0.0);
  }
}
