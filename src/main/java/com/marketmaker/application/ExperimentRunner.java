package com.marketmaker.application;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.marketmaker.simulation.Simulator;
import java.lang.management.ManagementFactory;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

public final class ExperimentRunner {
  private ExperimentRunner() {}

  public static ExperimentResult run(ExperimentSpec spec, ObjectMapper json, boolean measureSteps)
      throws Exception {
    long before = allocated();
    long started = System.nanoTime();
    var simulator =
        new Simulator(
            spec.simulation(),
            spec.opponents(),
            spec.features(),
            spec.parameters(),
            spec.market(),
            spec.adaptiveV2(),
            spec.adverseThresholds());
    long[] samples = measureSteps ? new long[spec.simulation().steps()] : null;
    int[] offset = {0};
    var summary =
        simulator.runMetrics(samples == null ? null : value -> samples[offset[0]++] = value);
    long elapsed = System.nanoTime() - started;
    long after = allocated();
    return new ExperimentResult(
        spec,
        sha256(json.writeValueAsBytes(spec)),
        elapsed,
        before < 0 || after < before ? null : after - before,
        stepPercentiles(samples),
        summary);
  }

  static java.util.Map<String, Long> stepPercentiles(long[] samples) {
    if (samples == null) return java.util.Map.of();
    java.util.Arrays.sort(samples);
    var percentiles = new java.util.LinkedHashMap<String, Long>();
    percentiles.put("p50", samples[(samples.length - 1) / 2]);
    percentiles.put("p95", samples[(int) Math.ceil(.95 * samples.length) - 1]);
    percentiles.put("p99", samples[(int) Math.ceil(.99 * samples.length) - 1]);
    if (samples.length >= 10_000)
      percentiles.put("p999", samples[(int) Math.ceil(.999 * samples.length) - 1]);
    return java.util.Collections.unmodifiableMap(percentiles);
  }

  static String sha256(byte[] data) {
    try {
      return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(data));
    } catch (NoSuchAlgorithmException e) {
      throw new IllegalStateException(e);
    }
  }

  private static long allocated() {
    var bean = ManagementFactory.getThreadMXBean();
    if (bean instanceof com.sun.management.ThreadMXBean allocations
        && allocations.isThreadAllocatedMemoryEnabled()) {
      return allocations.getThreadAllocatedBytes(Thread.currentThread().threadId());
    }
    return -1;
  }
}
