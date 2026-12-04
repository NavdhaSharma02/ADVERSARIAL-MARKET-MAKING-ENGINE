package com.marketmaker.analytics;

import com.marketmaker.domain.Side;

/** Owned execution and its contemporaneous valuation reference. */
public record FillAttribution(
    String executionId,
    Side side,
    long price,
    long quantity,
    long fee,
    long reference2,
    long executionEdge2) {}
