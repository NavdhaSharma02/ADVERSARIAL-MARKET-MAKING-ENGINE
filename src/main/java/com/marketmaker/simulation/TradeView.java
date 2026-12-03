package com.marketmaker.simulation;

public record TradeView(
    String id, long time, String side, long price, long quantity, boolean ours) {}
