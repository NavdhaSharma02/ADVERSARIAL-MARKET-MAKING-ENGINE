package com.marketmaker.analytics;

import com.marketmaker.domain.Order;
import com.marketmaker.simulation.ReferencePrice;
import java.util.*;

/** Records admitted orders even when no execution is observed. */
public final class QuoteOutcomeTracker {
  private static final class Entry {
    final Order order;
    final long intentStep;
    final long acknowledgementStep;
    final long queueAhead;
    final ReferencePrice reference;
    final double flow;
    final double imbalance;
    final double toxicity;
    final List<EconomicMarkoutTracker.Fill> fills = new ArrayList<>();
    final List<EconomicMarkoutTracker.Outcome> outcomes = new ArrayList<>();
    final List<EconomicMarkoutTracker.Censored> censored = new ArrayList<>();
    long filledQuantity;
    long fees;
    Long cancelled;
    Long expired;
    String status = "OPEN";

    Entry(
        Order order,
        long intentStep,
        long acknowledgementStep,
        long queueAhead,
        ReferencePrice reference,
        double flow,
        double imbalance,
        double toxicity) {
      this.order = order;
      this.intentStep = intentStep;
      this.acknowledgementStep = acknowledgementStep;
      this.queueAhead = queueAhead;
      this.reference = reference;
      this.flow = flow;
      this.imbalance = imbalance;
      this.toxicity = toxicity;
    }
  }

  private final Map<String, Entry> orders = new LinkedHashMap<>();
  private final Map<String, Entry> executions = new HashMap<>();
  private long filledOrders;

  public void admit(
      Order order,
      long intentStep,
      long acknowledgementStep,
      long queueAhead,
      ReferencePrice reference,
      double flow,
      double imbalance,
      double toxicity) {
    var entry =
        new Entry(
            order,
            intentStep,
            acknowledgementStep,
            queueAhead,
            reference,
            flow,
            imbalance,
            toxicity);
    if (orders.putIfAbsent(order.id(), entry) != null) {
      throw new IllegalStateException("duplicate admitted order");
    }
  }

  public void fill(String orderId, EconomicMarkoutTracker.Fill fill) {
    Entry entry = Objects.requireNonNull(orders.get(orderId), "unknown owned order");
    if (executions.putIfAbsent(fill.executionId(), entry) != null) {
      throw new IllegalStateException("duplicate execution outcome");
    }
    if (entry.filledQuantity == 0) filledOrders++;
    entry.filledQuantity = Math.addExact(entry.filledQuantity, fill.quantity());
    entry.fees = Math.addExact(entry.fees, fill.fee());
    if (entry.filledQuantity > entry.order.quantity()) throw new IllegalStateException("overfill");
    if (entry.filledQuantity == entry.order.quantity()) entry.status = "FILLED";
    entry.fills.add(fill);
  }

  public void cancel(String orderId, long step) {
    Entry entry = orders.get(orderId);
    if (entry != null) {
      entry.cancelled = step;
      entry.status = "CANCELLED";
    }
  }

  public void expire(String orderId, long step) {
    Entry entry = orders.get(orderId);
    if (entry != null) {
      entry.expired = step;
      entry.status = "EXPIRED";
    }
  }

  public void mature(EconomicMarkoutTracker.Outcome outcome) {
    executions.get(outcome.fill().executionId()).outcomes.add(outcome);
  }

  public void censor(EconomicMarkoutTracker.Censored outcome) {
    executions.get(outcome.fill().executionId()).censored.add(outcome);
  }

  public Map<String, Long> summary() {
    return Map.of("admittedOrders", (long) orders.size(), "ordersWithFills", filledOrders);
  }

  public List<QuoteOutcome> outcomes(String runId, String configurationId) {
    return orders.values().stream()
        .map(
            e ->
                new QuoteOutcome(
                    runId,
                    configurationId,
                    e.order.id(),
                    e.order.side(),
                    e.intentStep,
                    e.acknowledgementStep,
                    e.order.price(),
                    e.order.quantity(),
                    e.queueAhead,
                    e.reference,
                    e.flow,
                    e.imbalance,
                    e.toxicity,
                    e.filledQuantity,
                    e.fees,
                    List.copyOf(e.fills),
                    e.cancelled,
                    e.expired,
                    e.status,
                    List.copyOf(e.outcomes),
                    List.copyOf(e.censored)))
        .toList();
  }
}
