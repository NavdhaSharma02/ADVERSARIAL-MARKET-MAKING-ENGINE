package com.marketmaker.api;

import com.marketmaker.adversarial.OpponentConfig;
import com.marketmaker.simulation.*;
import com.marketmaker.strategy.*;
import jakarta.annotation.PreDestroy;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicReference;
import org.springframework.stereotype.Service;

/** All mutation runs on one owner; HTTP and streaming only see immutable publications. */
@Service
public final class SimulationService {
  private final ScheduledExecutorService owner =
      Executors.newSingleThreadScheduledExecutor(
          r -> {
            Thread t = new Thread(r, "simulation-owner");
            t.setDaemon(true);
            return t;
          });
  private final AtomicReference<DashboardState> publication =
      new AtomicReference<>(
          new DashboardState("IDLE", SimulationConfig.defaults(), null, List.of(), Map.of(), null));
  private final ArrayList<Snapshot> history = new ArrayList<>();
  private Simulator simulator;
  private SimulationConfig config = SimulationConfig.defaults();
  private String status = "IDLE";
  private OpponentConfig opponents = OpponentConfig.defaults();
  private StrategyOptions options = StrategyOptions.defaults(config.defenseEnabled());
  private StrategyParameters parameters = StrategyParameters.defaults();

  private Simulator create() {
    return new Simulator(config, opponents, options, parameters);
  }

  private long nextPublish, lastHistoryEvent, lastHistoryTime = -1;

  public SimulationService() {
    owner.scheduleWithFixedDelay(this::advance, 0, 10, TimeUnit.MILLISECONDS);
  }

  public DashboardState state() {
    return publication.get();
  }

  public DashboardState start(SimulationConfig requested) {
    return start(requested, OpponentConfig.defaults(), StrategyParameters.defaults());
  }

  public DashboardState start(
      SimulationConfig requested, OpponentConfig newOpponents, StrategyParameters newParameters) {
    return start(
        requested,
        newOpponents,
        newParameters,
        StrategyOptions.defaults(requested.defenseEnabled()));
  }

  public DashboardState start(
      SimulationConfig requested,
      OpponentConfig newOpponents,
      StrategyParameters newParameters,
      StrategyOptions newOptions) {
    Objects.requireNonNull(requested, "Configuration is required");
    if (requested.steps() > 20_000)
      throw new IllegalArgumentException(
          "Dashboard runs are limited to 20,000 steps; use CLI for larger workloads");
    return command(
        () -> {
          config = requested;
          opponents = newOpponents;
          parameters = newParameters;
          options = newOptions;
          simulator = create();
          history.clear();
          lastHistoryEvent = 0;
          lastHistoryTime = -1;
          status = "RUNNING";
          publish(null);
          return state();
        });
  }

  public DashboardState control(String action) {
    return command(
        () -> {
          switch (Objects.requireNonNull(action, "Action is required")) {
            case "pause" -> {
              require("RUNNING");
              status = "PAUSED";
            }
            case "resume" -> {
              require("PAUSED");
              status = "RUNNING";
            }
            case "stop" -> {
              require("RUNNING", "PAUSED");
              simulator.stop();
              status = "STOPPED";
            }
            case "reset" -> {
              simulator = null;
              history.clear();
              status = "IDLE";
            }
            case "replay" -> {
              simulator = create();
              history.clear();
              lastHistoryEvent = 0;
              lastHistoryTime = -1;
              status = "RUNNING";
            }
            default -> throw new IllegalArgumentException("Unknown action: " + action);
          }
          publish(null);
          return state();
        });
  }

  private void require(String... allowed) {
    if (Arrays.stream(allowed).noneMatch(status::equals))
      throw new IllegalArgumentException("Action unavailable while " + status);
  }

  private DashboardState command(Callable<DashboardState> action) {
    try {
      return owner.submit(action).get(10, TimeUnit.SECONDS);
    } catch (ExecutionException e) {
      if (e.getCause() instanceof IllegalArgumentException a) throw a;
      throw new IllegalStateException("Simulation command failed", e.getCause());
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
      throw new IllegalStateException("Interrupted", e);
    } catch (TimeoutException e) {
      throw new IllegalStateException("Simulation command timed out", e);
    }
  }

  private void advance() {
    if (!"RUNNING".equals(status)) return;
    try {
      for (int i = 0; i < 5 && !simulator.finished(); i++) {
        Snapshot snapshot = simulator.step();
        int stride = Math.max(1, config.steps() / 300);
        if (snapshot.step() % stride == 0 || simulator.finished()) {
          history.add(compact(snapshot));
          if (history.size() > 400) history.removeFirst();
        }
      }
      if (simulator.finished()) {
        status = "COMPLETED";
        publish(null);
      } else if (System.nanoTime() >= nextPublish) {
        publish(null);
        nextPublish = System.nanoTime() + 100_000_000L;
      }
    } catch (RuntimeException e) {
      status = "ERROR";
      publish(e.getClass().getSimpleName() + ": " + e.getMessage());
    }
  }

  private Snapshot compact(Snapshot s) {
    var events = s.events().stream().filter(e -> e.sequence() > lastHistoryEvent).toList();
    var trades = s.trades().stream().filter(t -> t.time() > lastHistoryTime).toList();
    if (!events.isEmpty()) lastHistoryEvent = events.getLast().sequence();
    lastHistoryTime = s.time();
    return new Snapshot(
        s.step(),
        s.time(),
        s.mid(),
        s.bestBid(),
        s.bestAsk(),
        s.ourBid(),
        s.ourAsk(),
        s.cash(),
        s.inventory(),
        s.reservedCash(),
        s.reservedInventory(),
        s.equity(),
        s.realizedPnl(),
        s.unrealizedPnl(),
        s.fees(),
        s.drawdown(),
        s.toxicity(),
        s.imbalance(),
        s.volatility(),
        s.regime(),
        s.riskStatus(),
        s.fills(),
        s.orders(),
        s.rejections(),
        List.of(),
        List.of(),
        trades,
        s.activeOrders(),
        events);
  }

  private void publish(String error) {
    Snapshot snapshot = simulator == null ? null : simulator.snapshot();
    Map<String, Object> summary =
        simulator == null || "ERROR".equals(status) ? Map.of() : simulator.metrics();
    publication.set(
        new DashboardState(
            status,
            config,
            snapshot,
            List.copyOf(history),
            summary,
            error,
            Map.of(
                "opponentWeights",
                opponents.weights(),
                "opponentQuantityMultiplier",
                opponents.quantityMultiplier(),
                "riskAversion",
                parameters.riskAversion(),
                "arrivalDecay",
                parameters.arrivalDecay(),
                "baseSize",
                parameters.baseSize(),
                "fixedHalfSpread",
                parameters.fixedHalfSpread()),
            simulator == null
                ? Map.of()
                : Map.of(
                    "toxicityEvidence",
                    simulator.toxicityEvidence(),
                    "markouts",
                    simulator.markouts())));
  }

  @PreDestroy
  public void close() {
    owner.shutdownNow();
    try {
      owner.awaitTermination(2, TimeUnit.SECONDS);
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
    }
  }
}
