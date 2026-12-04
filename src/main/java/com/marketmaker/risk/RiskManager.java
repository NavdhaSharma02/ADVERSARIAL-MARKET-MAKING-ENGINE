package com.marketmaker.risk;

import com.marketmaker.accounting.Ledger;
import com.marketmaker.domain.*;
import com.marketmaker.orderbook.OrderBook;
import java.util.*;

/** Independent, fail-closed reservation gate; never consumes strategy-private state. */
public final class RiskManager {
  public record Limits(
      long maxInventory,
      long maxOrderQuantity,
      int maxOrders,
      int maxPerWindow,
      long window,
      long maxAge,
      double maxDrawdown,
      double maxPriceDeviation,
      long maxOutstandingNotional,
      long maxPositionNotional) {
    public Limits(
        long maxInventory,
        long maxOrderQuantity,
        int maxOrders,
        int maxPerWindow,
        long window,
        long maxAge,
        double maxDrawdown,
        double maxPriceDeviation) {
      this(
          maxInventory,
          maxOrderQuantity,
          maxOrders,
          maxPerWindow,
          window,
          maxAge,
          maxDrawdown,
          maxPriceDeviation,
          Long.MAX_VALUE,
          Long.MAX_VALUE);
    }

    public Limits {
      if (maxInventory <= 0
          || maxOrderQuantity <= 0
          || maxOrders <= 0
          || maxPerWindow <= 0
          || window <= 0
          || maxAge < 0
          || !Double.isFinite(maxDrawdown)
          || maxDrawdown <= 0
          || maxDrawdown >= 1
          || !Double.isFinite(maxPriceDeviation)
          || maxPriceDeviation <= 0
          || maxOutstandingNotional <= 0
          || maxPositionNotional <= 0) throw new IllegalArgumentException("limits");
    }

    public static Limits defaults() {
      return new Limits(200, 20, 8, 30, 20, 50, 0.15, 0.08, 500_000, 2_500_000);
    }
  }

  public record Reservation(String id, Side side, long price, long quantity) {}

  private final Limits limits;
  private final int feeBps;
  private final Map<String, Reservation> open = new LinkedHashMap<>();
  private final Deque<Long> submissions = new ArrayDeque<>();
  private long peak;
  private boolean halted;
  private String status = "OK";

  public RiskManager(Limits limits, int feeBps, long initialEquity) {
    this.limits = Objects.requireNonNull(limits);
    if (feeBps < 0 || feeBps > 10000 || initialEquity <= 0)
      throw new IllegalArgumentException("risk initialization");
    this.feeBps = feeBps;
    peak = initialEquity;
  }

  private long cashFor(Reservation r) {
    if (r.side() != Side.BUY) return 0;
    long principal = Money.notional(r.price(), r.quantity());
    return Math.addExact(principal, Math.multiplyExact(Money.fee(r.price(), feeBps), r.quantity()));
  }

  public long reservedCash() {
    long n = 0;
    for (var r : open.values()) n = Math.addExact(n, cashFor(r));
    return n;
  }

  public long reservedInventory() {
    long n = 0;
    for (var r : open.values()) if (r.side() == Side.SELL) n = Math.addExact(n, r.quantity());
    return n;
  }

  public long reservedBuys() {
    long n = 0;
    for (var r : open.values()) if (r.side() == Side.BUY) n = Math.addExact(n, r.quantity());
    return n;
  }

  public long reservedSellProceeds() {
    long n = 0;
    for (var r : open.values())
      if (r.side() == Side.SELL) n = Math.addExact(n, Money.notional(r.price(), r.quantity()));
    return n;
  }

  public long outstandingNotional() {
    long n = 0;
    for (var r : open.values()) n = Math.addExact(n, Money.notional(r.price(), r.quantity()));
    return n;
  }

  public long worstCasePositionNotional(Ledger l, long mid) {
    return Money.notional(mid, Math.addExact(l.inventory(), reservedBuys()));
  }

  public boolean freshIntention(long observed, long now) {
    return observed >= 0 && now >= observed && now - observed <= limits.maxAge();
  }

  /** Retaining an existing reservation does not use a rate-limit slot or reserve again. */
  public boolean canRetain(Order order, Ledger ledger, long mid, long observed, long now) {
    update(ledger, mid);
    return !halted
        && freshIntention(observed, now)
        && order.expiresAt() > now
        && open.containsKey(order.id())
        && Math.abs(order.price() / (double) mid - 1) <= limits.maxPriceDeviation()
        && (order.side() == Side.SELL
            || worstCasePositionNotional(ledger, mid) <= limits.maxPositionNotional());
  }

  public boolean reserve(Order o, Ledger ledger, long mid, long observationTime, long now) {
    while (!submissions.isEmpty() && now - submissions.peekFirst() >= limits.window())
      submissions.removeFirst();
    update(ledger, mid);
    String reason = null;
    if (halted) reason = "CIRCUIT_BREAKER";
    else if (o.market() || o.expiresAt() <= now) reason = "ORDER_TYPE_OR_EXPIRY";
    else if (!freshIntention(observationTime, now)) reason = "STALE_DATA";
    else if (mid <= 0 || Math.abs(o.price() / (double) mid - 1) > limits.maxPriceDeviation())
      reason = "PRICE_COLLAR";
    else if (open.containsKey(o.id())) reason = "DUPLICATE";
    else if (o.quantity() > limits.maxOrderQuantity() || open.size() >= limits.maxOrders())
      reason = "ORDER_LIMIT";
    else if (submissions.size() >= limits.maxPerWindow()) reason = "RATE_LIMIT";
    else {
      try {
        Reservation r = new Reservation(o.id(), o.side(), o.price(), o.quantity());
        // Own orders are passive: their sell settlement is at the reserved maker price.
        if (o.side() == Side.SELL)
          Math.addExact(
              ledger.cash(),
              Math.addExact(reservedSellProceeds(), Money.notional(o.price(), o.quantity())));
        if (Math.addExact(outstandingNotional(), Money.notional(o.price(), o.quantity()))
            > limits.maxOutstandingNotional()) reason = "OUTSTANDING_NOTIONAL";
        else if (o.side() == Side.BUY
            && Money.notional(
                    mid,
                    Math.addExact(Math.addExact(ledger.inventory(), reservedBuys()), o.quantity()))
                > limits.maxPositionNotional()) reason = "POSITION_NOTIONAL";
        else if (o.side() == Side.BUY
            && (Math.addExact(reservedCash(), cashFor(r)) > ledger.cash()
                || Math.addExact(Math.addExact(ledger.inventory(), reservedBuys()), o.quantity())
                    > limits.maxInventory())) reason = "CASH_OR_INVENTORY_LIMIT";
        else if (o.side() == Side.SELL
            && Math.addExact(reservedInventory(), o.quantity()) > ledger.inventory())
          reason = "INVENTORY_UNAVAILABLE";
        else {
          open.put(o.id(), r);
          submissions.addLast(now);
          status = "OK";
          return true;
        }
      } catch (ArithmeticException e) {
        reason = "OVERFLOW";
      }
    }
    status = reason;
    return false;
  }

  public void release(String id) {
    open.remove(id);
  }

  public void filled(String id, long qty) {
    var r = open.get(id);
    if (r == null || qty <= 0 || qty > r.quantity())
      throw new IllegalStateException("unreserved fill");
    if (qty == r.quantity()) open.remove(id);
    else open.put(id, new Reservation(id, r.side(), r.price(), r.quantity() - qty));
  }

  public void update(Ledger ledger, long mid) {
    long equity = ledger.equity(mid);
    peak = Math.max(peak, equity);
    if (drawdown(ledger, mid) >= limits.maxDrawdown()) {
      halted = true;
      status = "CIRCUIT_BREAKER";
    }
  }

  public double drawdown(Ledger ledger, long mid) {
    return Math.max(0, (peak - ledger.equity(mid)) / (double) peak);
  }

  public boolean halted() {
    return halted;
  }

  public String status() {
    return status;
  }

  public Collection<Reservation> reservations() {
    return List.copyOf(open.values());
  }

  public void verify(Ledger l, List<OrderBook.Resting> orders, String owner) {
    if (outstandingNotional() > limits.maxOutstandingNotional()
        || reservedCash() > l.cash()
        || reservedInventory() > l.inventory()
        || Math.addExact(l.inventory(), reservedBuys()) > limits.maxInventory())
      throw new IllegalStateException("risk reservation invariant");
    Map<String, Reservation> expected = new HashMap<>();
    for (var e : orders)
      if (e.order().owner().equals(owner))
        expected.put(
            e.order().id(),
            new Reservation(e.order().id(), e.order().side(), e.order().price(), e.remaining()));
    if (!expected.equals(open)) throw new IllegalStateException("book/reservation mismatch");
  }
}
