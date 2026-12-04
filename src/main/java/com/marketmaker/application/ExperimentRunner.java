package com.marketmaker.application;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.marketmaker.simulation.Simulator;
import java.lang.management.ManagementFactory;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

public final class ExperimentRunner {
  private ExperimentRunner() {}

  public static ExperimentResult run(ExperimentSpec spec, ObjectMapper json) throws Exception {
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
    var summary = simulator.runMetrics();
    long elapsed = System.nanoTime() - started;
    long after = allocated();
    return new ExperimentResult(
        spec,
        sha256(json.writeValueAsBytes(spec)),
        elapsed,
        before < 0 || after < before ? null : after - before,
        summary);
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
