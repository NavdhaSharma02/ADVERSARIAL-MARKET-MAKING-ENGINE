package com.marketmaker.analytics;

import com.marketmaker.domain.Side;
import java.util.*;

/** Future marks mature offline; none of these diagnostics is available to the quoting strategy. */
public final class MarkoutTracker {
  public record Markout(
      String executionId,
      long time,
      long horizon,
      Side side,
      long quantity,
      double gross,
      double net,
      double selection) {}

  private record Pending(
      String id,
      long due,
      long time,
      Side side,
      long price,
      long quantity,
      long fee,
      long reference) {}

  private final int horizon;
  private final Deque<Pending> pending = new ArrayDeque<>();
  private final Deque<Markout> recent = new ArrayDeque<>();
  private long volume, matured;
  private double gross, net, selection;

  public MarkoutTracker(int horizon) {
    if (horizon <= 0) throw new IllegalArgumentException("horizon");
    this.horizon = horizon;
  }

  public void fill(
      String id, long time, Side side, long price, long quantity, long fee, long reference) {
    pending.addLast(
        new Pending(id, Math.addExact(time, horizon), time, side, price, quantity, fee, reference));
  }

  public void mark(long time, long mid) {
    while (!pending.isEmpty() && pending.peekFirst().due() <= time) {
      var p = pending.removeFirst();
      double sign = p.side() == Side.BUY ? 1 : -1;
      double g = sign * (mid - p.price()),
          n = g - p.fee() / (double) p.quantity(),
          sel = sign * (mid - p.reference());
      gross += g * p.quantity();
      net += n * p.quantity();
      selection += sel * p.quantity();
      volume = Math.addExact(volume, p.quantity());
      matured++;
      recent.addLast(new Markout(p.id(), time, horizon, p.side(), p.quantity(), g, n, sel));
      if (recent.size() > 100) recent.removeFirst();
    }
  }

  public List<Markout> recent() {
    return List.copyOf(recent);
  }

  public Map<String, Object> summary() {
    Map<String, Object> r = new LinkedHashMap<>();
    r.put("horizonSteps", horizon);
    r.put("maturedFills", matured);
    r.put("maturedVolume", volume);
    r.put("censoredFills", pending.size());
    r.put("grossCentsPerUnit", volume == 0 ? null : gross / volume);
    r.put("netCentsPerUnit", volume == 0 ? null : net / volume);
    r.put("selectionCentsPerUnit", volume == 0 ? null : selection / volume);
    return Collections.unmodifiableMap(r);
  }
}
