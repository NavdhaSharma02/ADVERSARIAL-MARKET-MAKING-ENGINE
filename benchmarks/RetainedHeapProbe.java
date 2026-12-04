import com.marketmaker.simulation.SimulationConfig;
import com.marketmaker.simulation.Simulator;
import java.lang.ref.Reference;

/** Diagnostic single-process observation after a requested full GC, not an object-size proof. */
public final class RetainedHeapProbe {
  public static void main(String[] args) {
    int steps = Integer.parseInt(args[0]);
    var simulator =
        new Simulator(
            new SimulationConfig(50001, steps, "ADAPTIVE_CONTROL", "MIXED", 2, 1, 2, 30, true));
    var result = simulator.runMetrics();
    System.gc();
    var runtime = Runtime.getRuntime();
    long used = runtime.totalMemory() - runtime.freeMemory();
    System.out.printf(
        "{\"steps\":%d,\"usedHeapAfterRequestedGcBytes\":%d,\"retainedOrderIds\":%s,\"retainedExecutionIds\":%s,\"pendingEconomicLabels\":%s,\"retainedAuditEvents\":%s,\"fills\":%s,\"riskStatus\":\"%s\"}%n",
        steps,
        used,
        result.get("retainedOrderIds"),
        result.get("retainedExecutionIds"),
        result.get("pendingEconomicLabels"),
        result.get("retainedAuditEvents"),
        result.get("fills"),
        result.get("riskStatus"));
    Reference.reachabilityFence(simulator);
  }
}
