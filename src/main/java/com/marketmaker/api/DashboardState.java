package com.marketmaker.api;

import com.marketmaker.simulation.SimulationConfig;
import com.marketmaker.simulation.Snapshot;
import java.util.List;
import java.util.Map;

/** Immutable publication boundary. Money and prices are integer cents. */
public record DashboardState(String status, SimulationConfig config, Snapshot snapshot,
                             List<Snapshot> history, Map<String, Object> summary, String error) {}
