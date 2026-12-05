package com.marketmaker.api;

import com.marketmaker.simulation.*;
import com.marketmaker.strategy.*;
import java.io.IOException;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.*;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

@RestController
@RequestMapping("/api")
public final class SimulationController {
  private final SimulationService service;
  private final boolean hosted = ApiSecurityFilter.hosted();
  private final Semaphore streams = new Semaphore(hosted ? 2 : 16);
  private final Semaphore hostedWork = new Semaphore(1);
  private final Semaphore comparison = new Semaphore(1);

  public SimulationController(SimulationService service) {
    this.service = service;
  }

  @GetMapping("/health")
  public Map<String, String> health() {
    return Map.of("status", "ok", "mode", "synthetic-simulation");
  }

  @GetMapping("/state")
  public DashboardState state() {
    return service.state();
  }

  @PostMapping("/run")
  public DashboardState run(@RequestBody RunRequest request) {
    if (!hosted) return service.start(request);
    checkHostedLimits(request, 5_000);
    acquireHostedWork();
    try {
      rejectIfActive();
      return service.start(request);
    } finally {
      hostedWork.release();
    }
  }

  public record Control(String action) {}

  @PostMapping("/control")
  public DashboardState control(@RequestBody Control control) {
    if (!hosted) return service.control(control.action());
    acquireHostedWork();
    try {
      if ("replay".equals(control.action())) rejectIfActive();
      return service.control(control.action());
    } finally {
      hostedWork.release();
    }
  }

  @GetMapping("/benchmarks")
  public ResponseEntity<?> benchmarks() {
    var path = java.nio.file.Path.of("results/benchmark.json");
    try {
      if (!java.nio.file.Files.exists(path))
        return ResponseEntity.status(404)
            .body(Map.of("error", "No saved benchmark. Run make benchmark on this host."));
      if (java.nio.file.Files.size(path) > 8_000_000)
        return ResponseEntity.status(503)
            .body(Map.of("error", "Benchmark artifact exceeds publication limit"));
      return ResponseEntity.ok(
          new com.fasterxml.jackson.databind.ObjectMapper().readTree(path.toFile()));
    } catch (java.io.IOException e) {
      return ResponseEntity.status(503).body(Map.of("error", "Saved benchmark cannot be read"));
    }
  }

  @GetMapping("/phase2")
  public ResponseEntity<?> phaseTwo() {
    var path = java.nio.file.Path.of("results/phase2/continuation/publication.json");
    try {
      if (!java.nio.file.Files.isRegularFile(path)) return ResponseEntity.notFound().build();
      if (java.nio.file.Files.size(path) > 1_000_000) return ResponseEntity.status(503).build();
      return ResponseEntity.ok(
          new com.fasterxml.jackson.databind.ObjectMapper().readTree(path.toFile()));
    } catch (java.io.IOException e) {
      return ResponseEntity.status(503).build();
    }
  }

  @GetMapping("/phase3")
  public ResponseEntity<?> phaseThree() {
    var validation = java.nio.file.Path.of("results/phase3/validation/selection-decision.json");
    var heldOut = java.nio.file.Path.of("results/phase3/final/decision.json");
    try {
      if (!java.nio.file.Files.isRegularFile(validation)) return ResponseEntity.notFound().build();
      if (java.nio.file.Files.size(validation) > 1_000_000
          || java.nio.file.Files.isRegularFile(heldOut)
              && java.nio.file.Files.size(heldOut) > 1_000_000) {
        return ResponseEntity.status(503).body(Map.of("error", "Phase III evidence exceeds publication limit"));
      }
      var mapper = new com.fasterxml.jackson.databind.ObjectMapper();
      var result = new LinkedHashMap<String, Object>();
      result.put("validation", mapper.readTree(validation.toFile()));
      result.put("final", java.nio.file.Files.isRegularFile(heldOut)
          ? mapper.readTree(heldOut.toFile()) : null);
      return ResponseEntity.ok(Collections.unmodifiableMap(result));
    } catch (java.io.IOException e) {
      return ResponseEntity.status(503).body(Map.of("error", "Phase III evidence cannot be read"));
    }
  }

  @GetMapping("/export")
  public ResponseEntity<DashboardState> export() {
    return ResponseEntity.ok()
        .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=amme-result.json")
        .body(service.state());
  }

  @PostMapping("/compare")
  public Map<String, Object> compare(@RequestBody RunRequest request) {
    if (!hosted) return compareRuns(request);
    checkHostedLimits(request, 2_000);
    acquireHostedWork();
    try {
      rejectIfActive();
      return compareRuns(request);
    } finally {
      hostedWork.release();
    }
  }

  private void checkHostedLimits(RunRequest request, int steps) {
    if (request.config().steps() > steps || request.marketOptions().arrivalsPerStep() > 2)
      throw new IllegalArgumentException("Hosted limit: " + steps + " steps and 2 arrivals per step");
  }

  private void acquireHostedWork() {
    if (!hostedWork.tryAcquire()) throw new BusyException("Engine is busy");
  }

  private void rejectIfActive() {
    String status = service.state().status();
    if ("RUNNING".equals(status) || "PAUSED".equals(status))
      throw new BusyException("Stop the active simulation first");
  }

  private Map<String, Object> compareRuns(RunRequest request) {
    SimulationConfig c = request.config();
    var opponents = request.opponents();
    var parameters = request.parameters();
    if (c.steps() > 10_000)
      throw new IllegalArgumentException("Comparison limited to 10,000 steps");
    if (!comparison.tryAcquire()) throw new BusyException("A comparison is already running");
    try {
      List<Map<String, Object>> results = new ArrayList<>();
      for (String strategy :
          List.of("FIXED", "INVENTORY", "VOLATILITY", "AVELLANEDA", "ADAPTIVE")) {
        SimulationConfig candidate =
            new SimulationConfig(
                c.seed(),
                c.steps(),
                strategy,
                c.regime(),
                c.latencySteps(),
                c.feeBps(),
                c.volatility(),
                c.liquidity(),
                c.defenseEnabled());
        results.add(
            Map.of(
                "strategy",
                strategy,
                "summary",
                compareOne(candidate, opponents, parameters, request)));
      }
      return Map.of("results", results);
    } finally {
      comparison.release();
    }
  }

  private static Map<String, Object> compareOne(
      SimulationConfig config,
      com.marketmaker.adversarial.OpponentConfig opponents,
      StrategyParameters parameters,
      RunRequest request) {
    var simulator =
        new Simulator(
            config,
            opponents,
            request.options(),
            parameters,
            request.marketOptions(),
            request.candidateA(),
            request.candidateB());
    simulator.runMetrics();
    return simulator.browserMetrics();
  }

  @GetMapping(value = "/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
  public SseEmitter stream() {
    if (!streams.tryAcquire()) throw new BusyException("Maximum live consumers reached");
    SseEmitter emitter = new SseEmitter(hosted ? 25_000L : 60_000L);
    AtomicBoolean closed = new AtomicBoolean();
    Runnable release =
        () -> {
          if (closed.compareAndSet(false, true)) streams.release();
        };
    emitter.onCompletion(release);
    emitter.onTimeout(release);
    emitter.onError(e -> release.run());
    // Bounded number of virtual I/O threads. There is no event queue: slow clients skip states.
    Thread.startVirtualThread(
        () -> {
          try {
            DashboardState previous = null;
            while (!closed.get()) {
              DashboardState current = service.state();
              if (!hosted || current != previous) {
                emitter.send(SseEmitter.event().name("state").data(current));
                previous = current;
              }
              Thread.sleep(hosted ? 750 : 250);
            }
          } catch (IOException | IllegalStateException e) {
            emitter.complete();
          } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            emitter.complete();
          } finally {
            release.run();
          }
        });
    return emitter;
  }

  private static final class BusyException extends RuntimeException {
    BusyException(String message) {
      super(message);
    }
  }

  @ExceptionHandler(BusyException.class)
  @ResponseStatus(HttpStatus.TOO_MANY_REQUESTS)
  public Map<String, String> busy(BusyException e) {
    return Map.of("error", e.getMessage());
  }

  @ExceptionHandler(IllegalArgumentException.class)
  @ResponseStatus(HttpStatus.BAD_REQUEST)
  public Map<String, String> invalid(IllegalArgumentException e) {
    return Map.of("error", String.valueOf(e.getMessage()));
  }
}
