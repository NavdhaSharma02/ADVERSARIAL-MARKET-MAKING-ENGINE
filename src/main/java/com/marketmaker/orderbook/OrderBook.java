package com.marketmaker.orderbook;

import com.marketmaker.domain.*;
import java.util.*;

/**
 * Single writer FIFO price-time matching. STP cancels the incoming remainder. IDs never reusable.
 */
public final class OrderBook {
  public record Resting(Order order, long remaining, long sequence) {}

  public record Level(long price, long quantity) {}

  public record Submission(List<Execution> executions, long remaining, String status) {
    public Submission {
      executions = List.copyOf(executions);
    }
  }

  private static final class Entry {
    final Order order;
    final long sequence;
    long remaining;

    Entry(Order o, long s) {
      order = o;
      sequence = s;
      remaining = o.quantity();
    }
  }

  private final NavigableMap<Long, LinkedHashMap<String, Entry>>
      bids = new TreeMap<>(Comparator.reverseOrder()),
      asks = new TreeMap<>();
  private final Map<String, Entry> live = new HashMap<>();
  private final Set<String> used = new HashSet<>();

  public int retainedOrderIdCount() {
    return used.size();
  }

  private long sequence, tradeSequence, lastTime;
  private final long tickSize, lotSize;

  public OrderBook() {
    this(1, 1);
  }

  public OrderBook(long tickSize, long lotSize) {
    if (tickSize <= 0 || lotSize <= 0)
      throw new IllegalArgumentException("tick/lot must be positive");
    this.tickSize = tickSize;
    this.lotSize = lotSize;
  }

  private NavigableMap<Long, LinkedHashMap<String, Entry>> levels(Side s) {
    return s == Side.BUY ? bids : asks;
  }

  private void validateAggregate(Order order, long now, String excluded) {
    if (order.market()) return;
    long total = order.quantity();
    var level = levels(order.side()).get(order.price());
    if (level != null)
      for (var e : level.values())
        if (!e.order.id().equals(excluded) && e.order.expiresAt() > now)
          total = Math.addExact(total, e.remaining);
  }

  public Submission submit(Order order, long now) {
    Objects.requireNonNull(order);
    if (now < lastTime || now < 0) throw new IllegalArgumentException("non-monotone time");
    if ((!order.market() && order.price() % tickSize != 0) || order.quantity() % lotSize != 0)
      throw new IllegalArgumentException("tick/lot violation");
    validateAggregate(order, now, null);
    if (!used.add(order.id())) throw new IllegalArgumentException("duplicate order id");
    expire(now);
    if (order.expiresAt() <= now) return new Submission(List.of(), order.quantity(), "EXPIRED");
    Entry incoming = new Entry(order, ++sequence);
    List<Execution> trades = new ArrayList<>();
    var opposite = levels(order.side().opposite());
    String status = "FILLED";
    while (incoming.remaining > 0 && !opposite.isEmpty()) {
      var best = opposite.firstEntry();
      long price = best.getKey();
      if (!order.market()
          && (order.side() == Side.BUY ? price > order.price() : price < order.price())) break;
      Entry maker = best.getValue().values().iterator().next();
      if (maker.order.owner().equals(order.owner())) {
        status = "SELF_TRADE_PREVENTED";
        break;
      }
      long qty = Math.min(incoming.remaining, maker.remaining);
      trades.add(
          new Execution(
              "T" + (++tradeSequence),
              now,
              maker.order.id(),
              order.id(),
              maker.order.owner(),
              order.owner(),
              order.side(),
              price,
              qty));
      incoming.remaining -= qty;
      maker.remaining -= qty;
      if (maker.remaining == 0) remove(maker);
    }
    if (incoming.remaining > 0 && !order.market() && !status.equals("SELF_TRADE_PREVENTED")) {
      levels(order.side())
          .computeIfAbsent(order.price(), p -> new LinkedHashMap<>())
          .put(order.id(), incoming);
      live.put(order.id(), incoming);
      status = "OPEN";
    } else if (incoming.remaining > 0 && order.market() && !status.equals("SELF_TRADE_PREVENTED"))
      status = "CANCELED_REMAINDER";
    return new Submission(trades, incoming.remaining, status);
  }

  private void remove(Entry e) {
    var side = levels(e.order.side());
    var level = side.get(e.order.price());
    level.remove(e.order.id());
    if (level.isEmpty()) side.remove(e.order.price());
    live.remove(e.order.id());
  }

  public boolean cancel(String id, String owner) {
    Entry e = live.get(id);
    if (e == null || !e.order.owner().equals(owner)) return false;
    remove(e);
    return true;
  }

  /**
   * Cancel/replace always loses priority, including quantity reductions; invalid replacement leaves
   * old order intact.
   */
  public Submission amend(String id, String owner, Order replacement, long now) {
    Entry old = live.get(id);
    if (old == null || !old.order.owner().equals(owner))
      throw new IllegalArgumentException("unknown order");
    if (old.order.expiresAt() <= now
        || replacement.expiresAt() <= now
        || !replacement.owner().equals(owner)
        || replacement.side() != old.order.side()
        || used.contains(replacement.id())
        || now < lastTime
        || now < 0
        || (!replacement.market() && replacement.price() % tickSize != 0)
        || replacement.quantity() % lotSize != 0)
      throw new IllegalArgumentException("invalid replacement");
    validateAggregate(replacement, now, id);
    cancel(id, owner);
    return submit(replacement, now);
  }

  public List<String> expire(long now) {
    if (now < lastTime || now < 0) throw new IllegalArgumentException("non-monotone time");
    lastTime = now;
    List<Entry> expired =
        live.values().stream()
            .filter(e -> e.order.expiresAt() <= now)
            .sorted(Comparator.comparingLong(e -> e.sequence))
            .toList();
    expired.forEach(this::remove);
    return expired.stream().map(e -> e.order.id()).toList();
  }

  public List<Resting> orders() {
    return live.values().stream()
        .sorted(Comparator.comparingLong(e -> e.sequence))
        .map(e -> new Resting(e.order, e.remaining, e.sequence))
        .toList();
  }

  public List<Level> depth(Side side, int limit) {
    if (limit < 0) throw new IllegalArgumentException("limit");
    List<Level> out = new ArrayList<>();
    for (var level : levels(side).entrySet()) {
      if (out.size() >= limit) break;
      long qty = 0;
      for (Entry e : level.getValue().values()) qty = Math.addExact(qty, e.remaining);
      out.add(new Level(level.getKey(), qty));
    }
    return List.copyOf(out);
  }

  public long best(Side side) {
    var map = levels(side);
    return map.isEmpty() ? 0 : map.firstKey();
  }

  public void verify() {
    int count = 0;
    for (Side s : Side.values())
      for (var level : levels(s).entrySet()) {
        long previous = 0;
        for (Entry e : level.getValue().values()) {
          if (e.remaining <= 0
              || e.remaining > e.order.quantity()
              || e.order.side() != s
              || e.order.price() != level.getKey()
              || e.sequence <= previous
              || live.get(e.order.id()) != e) throw new IllegalStateException("book invariant");
          previous = e.sequence;
          count++;
        }
      }
    if (count != live.size()
        || (!bids.isEmpty() && !asks.isEmpty() && bids.firstKey() >= asks.firstKey()))
      throw new IllegalStateException("crossed/inconsistent book");
  }
}
