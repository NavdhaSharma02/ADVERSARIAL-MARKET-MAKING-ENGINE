package com.marketmaker.simulation;

import java.util.List;

public record Snapshot(
    int step,
    long time,
    long mid,
    long bestBid,
    long bestAsk,
    long ourBid,
    long ourAsk,
    long cash,
    long inventory,
    long reservedCash,
    long reservedInventory,
    long equity,
    long realizedPnl,
    long unrealizedPnl,
    long fees,
    double drawdown,
    double toxicity,
    double imbalance,
    double volatility,
    String regime,
    String riskStatus,
    long fills,
    long orders,
    long rejections,
    List<DepthLevel> bids,
    List<DepthLevel> asks,
    List<TradeView> trades,
    List<OrderView> activeOrders,
    List<AuditEvent> events) {
  public Snapshot {
    bids = List.copyOf(bids);
    asks = List.copyOf(asks);
    trades = List.copyOf(trades);
    activeOrders = List.copyOf(activeOrders);
    events = List.copyOf(events);
  }
}
