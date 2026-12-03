package com.marketmaker.simulation;

import java.util.*;

public record SimulationResult(
    SimulationConfig config, Map<String, Object> summary, List<Snapshot> history) {
  public SimulationResult {
    summary = Collections.unmodifiableMap(new LinkedHashMap<>(summary));
    history = List.copyOf(history);
  }
}
