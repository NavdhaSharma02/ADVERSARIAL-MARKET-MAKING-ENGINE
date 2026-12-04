package com.marketmaker.application;

import java.util.Map;

public record ExperimentResult(
    ExperimentSpec spec,
    String configurationSha256,
    long elapsedNanos,
    Long allocatedBytes,
    Map<String, Long> stepLatencyNanos,
    Map<String, Object> summary) {}
