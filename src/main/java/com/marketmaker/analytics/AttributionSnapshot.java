package com.marketmaker.analytics;

/** Monetary fields are doubled cents, except cash which is settled cents. */
public record AttributionSnapshot(
    long initialMarkedEquity2,
    long markedEquity2,
    long cash,
    long inventory,
    long reference2,
    long executionEdge2,
    long inventoryRevaluation2,
    long fees2,
    long netPnl2,
    long fundedInventoryCarry2,
    long activeInventoryCarry2,
    long excessVsFundedHold2,
    long residual2,
    long legacyEquityBridge2) {}
