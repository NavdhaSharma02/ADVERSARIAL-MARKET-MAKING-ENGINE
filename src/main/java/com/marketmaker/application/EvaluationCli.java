package com.marketmaker.application;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.marketmaker.simulation.*;
import java.lang.management.*;
import java.nio.file.*;
import java.util.*;

/** Headless evaluation. No Spring context, web server, credentials or market data needed. */
public final class EvaluationCli {
    private static final ObjectMapper JSON = new ObjectMapper().enable(SerializationFeature.INDENT_OUTPUT);
    private static final List<String> STRATEGIES = List.of("FIXED", "INVENTORY", "VOLATILITY", "AVELLANEDA", "ADAPTIVE");
    private static final List<String> REGIMES = List.of("STABLE", "TRENDING", "MEAN_REVERTING", "HIGH_VOLATILITY", "LOW_LIQUIDITY", "SHOCK", "TOXIC", "AGGRESSIVE", "MIXED");
    private EvaluationCli() {}
    public static void main(String[] args) throws Exception {
        String mode = args.length > 0 ? args[0] : "sample";
        Path output = Path.of(args.length > 1 ? args[1] : "results/" + mode + ".json");
        Object report = switch (mode) {
            case "sample" -> sample();
            case "benchmark" -> benchmark();
            case "calibrate" -> calibrate();
            default -> throw new IllegalArgumentException("Use sample, benchmark or calibrate");
        };
        Files.createDirectories(output.toAbsolutePath().getParent());
        JSON.writeValue(output.toFile(), report);
        if (report instanceof Map<?, ?> m) {
            Map<Object,Object> concise = new LinkedHashMap<>(m);
            concise.remove("history"); concise.remove("rows"); concise.remove("scale");
            concise.remove("training"); concise.remove("validation");
            System.out.println(JSON.writeValueAsString(concise));
        }
        System.out.println("Saved " + output.toAbsolutePath());
    }
    private static Map<String, Object> environment() {
        Map<String, Object> env = new LinkedHashMap<>();
        env.put("java", System.getProperty("java.runtime.version")); env.put("vm", System.getProperty("java.vm.name"));
        env.put("os", System.getProperty("os.name") + " " + System.getProperty("os.version"));
        env.put("arch", System.getProperty("os.arch")); env.put("processors", Runtime.getRuntime().availableProcessors());
        env.put("maxHeapBytes", Runtime.getRuntime().maxMemory()); env.put("timestampUtc", java.time.Instant.now().toString());
        env.put("input", "SYNTHETIC; integer cents; no real-world return or annualization claim");
        return env;
    }
    private static SimulationConfig config(long seed, int steps, String strategy, String regime, int latency, int fees, boolean defense) {
        return new SimulationConfig(seed, steps, strategy, regime, latency, fees, 2.0, 30, defense);
    }
    private static Map<String, Object> sample() {
        SimulationConfig c = config(42, 2000, "ADAPTIVE", "MIXED", 2, 1, true);
        long start = System.nanoTime(); SimulationResult first = new Simulator(c).run(); long elapsed = System.nanoTime() - start;
        SimulationResult second = new Simulator(c).run();
        if (!first.equals(second)) throw new IllegalStateException("Replay is not deterministic");
        Map<String, Object> report = new LinkedHashMap<>();
        report.put("environment", environment()); report.put("config", c); report.put("summary", first.summary());
        report.put("simulationRuntimeMs", elapsed / 1e6); report.put("stepsPerSecond", c.steps() * 1e9 / elapsed);
        report.put("deterministicReplay", true); report.put("history", first.history().stream().filter(x -> x.step() % 20 == 0).map(x -> Map.of("step",x.step(),"mid",x.mid(),"equity",x.equity(),"inventory",x.inventory(),"toxicity",x.toxicity(),"drawdown",x.drawdown())).toList());
        return report;
    }
    private static Map<String, Object> benchmark() {
        // Dedicated warm-up seeds are never reported as evaluation results.
        for (int i = 0; i < 5; i++) new Simulator(config(9000 + i, 2000, "ADAPTIVE", "MIXED", 2, 1, true)).run();
        List<Map<String, Object>> rows = new ArrayList<>();
        for (String regime : REGIMES) for (long seed : new long[]{101, 102, 103, 104, 105}) for (String strategy : STRATEGIES)
            rows.add(measure(config(seed, 2000, strategy, regime, 2, 1, true), "out-of-sample"));
        for (long seed : new long[]{101, 102, 103, 104, 105}) {
            rows.add(measure(config(seed, 2000, "ADAPTIVE", "MIXED", 2, 1, false), "defense-ablation"));
            rows.add(measure(config(seed, 2000, "ADAPTIVE", "MIXED", 10, 1, true), "delayed-execution"));
            rows.add(measure(config(seed, 2000, "ADAPTIVE", "MIXED", 2, 10, true), "higher-fees"));
        }
        List<Map<String, Object>> scale = new ArrayList<>();
        for (int steps : new int[]{2000, 20000}) for (long seed : new long[]{201, 202, 203})
            scale.add(measure(config(seed, steps, "ADAPTIVE", "MIXED", 2, 1, true), "scale"));
        return Map.of("environment", environment(), "methodology", "Five warm-ups, paired exogenous seeds101..105, single-thread sequential runs; step latency includes simulation, invariant assertions and snapshot allocation; no annualized Sharpe", "rows", rows, "scale", scale);
    }
    private static Map<String, Object> measure(SimulationConfig c, String group) {
        Simulator simulator = new Simulator(c); long[] samples = new long[c.steps()];
        long gcBefore = gcCount(), gcTimeBefore = gcTime(); long processBefore = processCpu();
        long start = System.nanoTime(); int n = 0;
        while (!simulator.finished()) { long a = System.nanoTime(); simulator.step(); samples[n++] = System.nanoTime() - a; }
        long nanos = System.nanoTime() - start;
        SimulationResult result = simulator.run(); Arrays.sort(samples, 0, n);
        Map<String, Object> row = new LinkedHashMap<>(); row.put("group", group); row.put("config", c); row.put("summary", result.summary());
        row.put("runtimeMs", nanos / 1e6); row.put("stepsPerSecond", n * 1e9 / nanos);
        row.put("latencyMeanNs", Arrays.stream(samples, 0, n).average().orElseThrow());
        row.put("latencyP50Ns", percentile(samples,n,.5)); row.put("latencyP95Ns", percentile(samples,n,.95)); row.put("latencyP99Ns", percentile(samples,n,.99));
        row.put("latencyP999Ns", n >= 10_000 ? percentile(samples,n,.999) : null);
        row.put("heapUsedAfterBytes", ManagementFactory.getMemoryMXBean().getHeapMemoryUsage().getUsed());
        row.put("gcCount", gcCount()-gcBefore); row.put("gcTimeMs", gcTime()-gcTimeBefore);
        long cpu = processCpu(); row.put("processCpuMs", cpu < 0 || processBefore < 0 ? null : (cpu-processBefore)/1e6);
        return row;
    }
    private static long percentile(long[] a, int n, double p) { return a[Math.max(0,(int)Math.ceil(n*p)-1)]; }
    private static long gcCount() { return ManagementFactory.getGarbageCollectorMXBeans().stream().mapToLong(b -> Math.max(0,b.getCollectionCount())).sum(); }
    private static long gcTime() { return ManagementFactory.getGarbageCollectorMXBeans().stream().mapToLong(b -> Math.max(0,b.getCollectionTime())).sum(); }
    private static long processCpu() { return ManagementFactory.getOperatingSystemMXBean() instanceof com.sun.management.OperatingSystemMXBean os ? os.getProcessCpuTime() : -1; }
    private static Map<String, Object> calibrate() {
        List<Map<String,Object>> training = new ArrayList<>(), validation = new ArrayList<>();
        for (long seed : new long[]{11,12,13}) for (String strategy : STRATEGIES)
            training.add(measure(config(seed,2000,strategy,"MIXED",2,1,true),"training"));
        for (long seed : new long[]{21,22,23}) for (boolean defense : new boolean[]{true,false})
            validation.add(measure(config(seed,2000,"ADAPTIVE","MIXED",2,1,defense),"validation"));
        return Map.of("environment",environment(),"training",training,"validation",validation,
            "selectionRule","Defaults frozen before evaluation seeds101..105; these reports characterize sensitivities, not proof of optimal calibration");
    }
}
