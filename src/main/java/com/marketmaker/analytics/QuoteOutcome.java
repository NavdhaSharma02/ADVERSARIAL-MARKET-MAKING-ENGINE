package com.marketmaker.analytics;

import com.marketmaker.domain.Side;
import com.marketmaker.simulation.ReferencePrice;
import java.util.List;

public record QuoteOutcome(
    String runId,
    String configurationId,
    String orderId,
    Side side,
    long intentStep,
    long acknowledgementStep,
    long price,
    long admittedQuantity,
    long initialQueueAhead,
    ReferencePrice placementReference,
    double signedAggressiveFlow,
    double depthImbalance,
    double toxicity,
    long filledQuantity,
    long actualFees,
    List<EconomicMarkoutTracker.Fill> partialFills,
    Long cancellationStep,
    Long expirationStep,
    String status,
    List<EconomicMarkoutTracker.Outcome> markouts,
    List<EconomicMarkoutTracker.Censored> censoredMarkouts) {}
