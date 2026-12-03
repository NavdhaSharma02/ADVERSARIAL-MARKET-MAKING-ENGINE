package com.marketmaker.api;

import com.marketmaker.simulation.*;
import jakarta.annotation.PreDestroy;
import org.springframework.stereotype.Service;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicReference;

/** All mutation runs on one owner; HTTP and streaming only see immutable publications. */
@Service
public final class SimulationService {
    private final ScheduledExecutorService owner = Executors.newSingleThreadScheduledExecutor(r -> {
        Thread t = new Thread(r, "simulation-owner"); t.setDaemon(true); return t;
    });
    private final AtomicReference<DashboardState> publication = new AtomicReference<>(
        new DashboardState("IDLE", SimulationConfig.defaults(), null, List.of(), Map.of(), null));
    private final ArrayList<Snapshot> history = new ArrayList<>();
    private Simulator simulator;
    private SimulationConfig config = SimulationConfig.defaults();
    private String status = "IDLE";
    private long nextPublish;
    public SimulationService() { owner.scheduleWithFixedDelay(this::advance, 0, 10, TimeUnit.MILLISECONDS); }
    public DashboardState state() { return publication.get(); }

    public DashboardState start(SimulationConfig requested) {
        Objects.requireNonNull(requested, "Configuration is required");
        if (requested.steps() > 20_000) throw new IllegalArgumentException("Dashboard runs are limited to 20,000 steps; use CLI for larger workloads");
        return command(() -> {
            config = requested; simulator = new Simulator(config); history.clear(); status = "RUNNING";
            publish(null); return state();
        });
    }
    public DashboardState control(String action) {
        return command(() -> {
            switch (Objects.requireNonNull(action, "Action is required")) {
                case "pause" -> { require("RUNNING"); status = "PAUSED"; }
                case "resume" -> { require("PAUSED"); status = "RUNNING"; }
                case "stop" -> { require("RUNNING", "PAUSED"); status = "STOPPED"; }
                case "reset" -> { simulator = null; history.clear(); status = "IDLE"; }
                case "replay" -> { simulator = new Simulator(config); history.clear(); status = "RUNNING"; }
                default -> throw new IllegalArgumentException("Unknown action: " + action);
            }
            publish(null); return state();
        });
    }
    private void require(String... allowed) {
        if (Arrays.stream(allowed).noneMatch(status::equals)) throw new IllegalArgumentException("Action unavailable while " + status);
    }
    private DashboardState command(Callable<DashboardState> action) {
        try { return owner.submit(action).get(10, TimeUnit.SECONDS); }
        catch (ExecutionException e) {
            if (e.getCause() instanceof IllegalArgumentException a) throw a;
            throw new IllegalStateException("Simulation command failed", e.getCause());
        } catch (InterruptedException e) { Thread.currentThread().interrupt(); throw new IllegalStateException("Interrupted", e); }
        catch (TimeoutException e) { throw new IllegalStateException("Simulation command timed out", e); }
    }
    private void advance() {
        if (!"RUNNING".equals(status)) return;
        try {
            for (int i = 0; i < 5 && !simulator.finished(); i++) {
                Snapshot snapshot = simulator.step();
                int stride = Math.max(1, config.steps() / 1000);
                if (snapshot.step() % stride == 0 || simulator.finished()) {
                    history.add(snapshot);
                    if (history.size() > 2000) history.removeFirst();
                }
            }
            if (simulator.finished()) { status = "COMPLETED"; publish(null); }
            else if (System.nanoTime() >= nextPublish) { publish(null); nextPublish = System.nanoTime() + 100_000_000L; }
        } catch (RuntimeException e) { status = "ERROR"; publish(e.getClass().getSimpleName() + ": " + e.getMessage()); }
    }
    private void publish(String error) {
        Snapshot snapshot = simulator == null ? null : simulator.snapshot();
        Map<String, Object> summary = "COMPLETED".equals(status) ? simulator.run().summary() : Map.of();
        publication.set(new DashboardState(status, config, snapshot, List.copyOf(history), summary, error));
    }
    @PreDestroy public void close() {
        owner.shutdownNow();
        try { owner.awaitTermination(2, TimeUnit.SECONDS); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
    }
}
