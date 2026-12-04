import com.marketmaker.analytics.QuoteOutcome;
import com.marketmaker.simulation.SimulationConfig;
import com.marketmaker.simulation.Simulator;
import java.lang.management.ManagementFactory;
import java.util.List;
import java.util.Map;

/** Alternating full-history and metrics-only runs with matching financial outputs. */
public final class SnapshotOverheadProbe {
  private record Measurement(
      Map<String, Object> summary,
      long nanos,
      long allocatedBytes,
      Object quoteIntent,
      Object quoteReasons,
      List<QuoteOutcome> outcomes) {}

  private static Measurement run(boolean history, long seed) {
    var simulator =
        new Simulator(
            new SimulationConfig(seed, 2000, "ADAPTIVE_CONTROL", "MIXED", 2, 1, 2, 30, true));
    var bean = (com.sun.management.ThreadMXBean) ManagementFactory.getThreadMXBean();
    long id = Thread.currentThread().threadId();
    long before = bean.getThreadAllocatedBytes(id);
    long start = System.nanoTime();
    var summary = history ? simulator.run().summary() : simulator.runMetrics();
    long elapsed = System.nanoTime() - start;
    long allocated = bean.getThreadAllocatedBytes(id) - before;
    var diagnostics = simulator.researchDiagnostics();
    return new Measurement(
        summary,
        elapsed,
        allocated,
        diagnostics.get("quoteIntent"),
        diagnostics.get("quoteReasons"),
        simulator.quoteOutcomes("probe", "probe"));
  }

  public static void main(String[] args) {
    run(true, 50001);
    run(false, 50001);
    for (long seed = 50001; seed <= 50005; seed++) {
      var full = run(true, seed);
      var metrics = run(false, seed);
      for (String key :
          new String[] {
            "inventory",
            "pnl",
            "fees",
            "fills",
            "publicAttribution",
            "exogenousAttribution",
            "exogenousPathSha256"
          }) {
        if (!full.summary().containsKey(key)
            || !metrics.summary().containsKey(key)
            || !java.util.Objects.equals(full.summary().get(key), metrics.summary().get(key)))
          throw new IllegalStateException("Output mismatch for " + key + " seed " + seed);
      }
      if (!java.util.Objects.equals(full.quoteIntent(), metrics.quoteIntent())
          || !java.util.Objects.equals(full.quoteReasons(), metrics.quoteReasons())
          || !full.outcomes().equals(metrics.outcomes()))
        throw new IllegalStateException("Decision or quote outcome mismatch for seed " + seed);
      System.out.printf(
          "{\"seed\":%d,\"fullNanos\":%d,\"metricsNanos\":%d,\"fullAllocatedBytes\":%d,\"metricsAllocatedBytes\":%d,\"fullSamples\":%s,\"metricsSamples\":%s}%n",
          seed,
          full.nanos(),
          metrics.nanos(),
          full.allocatedBytes(),
          metrics.allocatedBytes(),
          full.summary().get("historySamples"),
          metrics.summary().get("historySamples"));
    }
  }
}
