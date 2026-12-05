package com.marketmaker.api;

import static org.junit.jupiter.api.Assertions.*;

import com.marketmaker.application.ServerApplication;
import java.util.*;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.*;

@SpringBootTest(
    classes = ServerApplication.class,
    webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
    properties = {"server.address=127.0.0.1"})
class SimulationApiTest {
  @Autowired TestRestTemplate http;

  private Map<String, Object> config(int steps) {
    return Map.of(
        "seed",
        42,
        "steps",
        steps,
        "strategy",
        "ADAPTIVE",
        "regime",
        "MIXED",
        "latencySteps",
        2,
        "feeBps",
        1,
        "volatility",
        2.0,
        "liquidity",
        30,
        "defenseEnabled",
        true);
  }

  @BeforeEach
  void reset() {
    http.postForEntity("/api/control", Map.of("action", "reset"), Map.class);
  }

  @Test
  void marketModelSettingsReachTheSimulationAndRejectInvalidArrivals() {
    var request = new HashMap<String, Object>(config(100));
    request.put("marketModel", "PERSISTENT_V2");
    request.put("cancellationProbability", .25);
    request.put("externalTtl", 45);
    request.put("repricingTicks", 12);
    request.put("arrivalsPerStep", 5);
    request.put("competitorPlacementLatency", 3);
    request.put("competitorCancellationLatency", 7);
    var response = http.postForEntity("/api/run", request, Map.class);
    assertEquals(200, response.getStatusCode().value());
    var options = (Map<?, ?>) ((Map<?, ?>) response.getBody().get("runOptions")).get("marketModel");
    assertEquals(.25, ((Number) options.get("cancellationProbability")).doubleValue());
    assertEquals(45, ((Number) options.get("externalTtl")).intValue());
    assertEquals(12, ((Number) options.get("repricingTicks")).intValue());
    assertEquals(5, ((Number) options.get("arrivalsPerStep")).intValue());
    assertEquals(3, ((Number) options.get("competitorPlacementLatency")).intValue());
    assertEquals(7, ((Number) options.get("competitorCancellationLatency")).intValue());
    http.postForEntity("/api/control", Map.of("action", "reset"), Map.class);
    request.put("arrivalsPerStep", 11);
    assertEquals(400, http.postForEntity("/api/run", request, Map.class).getStatusCode().value());
    request.put("arrivalsPerStep", 1);
    request.put("competitorCancellationLatency", -1);
    assertEquals(400, http.postForEntity("/api/run", request, Map.class).getStatusCode().value());
  }

  @Test
  void defaultIdleApiStatePublishesPromotedPreset() {
    var state = http.getForObject("/api/state", Map.class);
    var options = (Map<?, ?>) state.get("runOptions");
    assertEquals("PHASE3_PROMOTED_ADAPTIVE_V2", options.get("strategyPreset"));
    assertEquals(1.0, ((Number) ((Map<?, ?>) options.get("candidateA")).get("betaW")).doubleValue());
  }

  @Test
  void defaultAdaptiveV2ApiRunReportsFrozenPromotedConfiguration() {
    var request = new HashMap<String, Object>(config(100));
    request.put("strategy", "ADAPTIVE_V2");
    var response = http.postForEntity("/api/run", request, Map.class);
    assertEquals(200, response.getStatusCode().value());
    var options = (Map<?, ?>) response.getBody().get("runOptions");
    assertEquals("PHASE3_PROMOTED_ADAPTIVE_V2", options.get("strategyPreset"));
    var candidate = (Map<?, ?>) options.get("candidateA");
    assertEquals(1.0, ((Number) candidate.get("betaW")).doubleValue());
    assertEquals(0.24, ((Number) candidate.get("inventoryCoefficient")).doubleValue());
    assertEquals(3, ((Number) candidate.get("baseQuantity")).intValue());
    var features = (Map<?, ?>) options.get("features");
    assertEquals(true, features.get("preserveQueue"));
    assertEquals(10, features.get("maximumRetainedQuoteAge"));
  }

  @Test
  void liveControlsAndRealFinancialData() throws Exception {
    assertEquals("ok", http.getForObject("/api/health", Map.class).get("status"));
    assertEquals(
        200, http.postForEntity("/api/run", config(2000), Map.class).getStatusCode().value());
    var paused = http.postForObject("/api/control", Map.of("action", "pause"), Map.class);
    assertEquals("PAUSED", paused.get("status"));
    Object step = ((Map<?, ?>) paused.get("snapshot")).get("step");
    Thread.sleep(80);
    assertEquals(
        step, ((Map<?, ?>) http.getForObject("/api/state", Map.class).get("snapshot")).get("step"));
    assertEquals(
        "RUNNING",
        http.postForObject("/api/control", Map.of("action", "resume"), Map.class).get("status"));
    assertEquals(
        "STOPPED",
        http.postForObject("/api/control", Map.of("action", "stop"), Map.class).get("status"));
    assertEquals(
        "RUNNING",
        http.postForObject("/api/control", Map.of("action", "replay"), Map.class).get("status"));
    ResponseEntity<String> export = http.getForEntity("/api/export", String.class);
    assertTrue(export.getHeaders().getFirst("Content-Disposition").contains("amme-result.json"));
    assertTrue(export.getBody().contains("equity"));
  }

  @Test
  void phaseThreeEndpointServesVerifiedHistoricalAndHeldOutResults() {
    var result = http.getForObject("/api/phase3", Map.class);
    assertNotNull(result);
    var validation = (Map<?, ?>) result.get("validation");
    var heldOut = (Map<?, ?>) result.get("final");
    assertEquals("QUALIFIED", validation.get("decision"));
    assertEquals("adaptive_v2", validation.get("selectedCandidate"));
    assertEquals("PROMOTE", heldOut.get("decision"));
    assertEquals(false, heldOut.get("absoluteProfitabilityEstablished"));
  }

  @Test
  void completeFlowAndPairedComparison() throws Exception {
    http.postForEntity("/api/run", config(50), Map.class);
    Map<?, ?> state = Map.of();
    for (int i = 0; i < 100; i++) {
      state = http.getForObject("/api/state", Map.class);
      if ("COMPLETED".equals(state.get("status"))) break;
      Thread.sleep(20);
    }
    assertEquals("COMPLETED", state.get("status"));
    assertFalse(((Map<?, ?>) state.get("summary")).isEmpty());
    var comparison = http.postForObject("/api/compare", config(50), Map.class);
    var rows = (List<?>) comparison.get("results");
    assertEquals(5, rows.size());
    assertTrue(rows.toString().contains("ADAPTIVE"));
  }

  @Test
  void invalidRequestsCannotCorruptState() {
    assertEquals(
        400,
        http.postForEntity("/api/control", Map.of("action", "resume"), Map.class)
            .getStatusCode()
            .value());
    assertEquals(
        400,
        http.postForEntity("/api/control", Map.of("action", "unknown"), Map.class)
            .getStatusCode()
            .value());
    assertEquals(
        400, http.postForEntity("/api/run", config(-1), Map.class).getStatusCode().value());
    assertEquals("IDLE", http.getForObject("/api/state", Map.class).get("status"));
  }

  @Test
  void rejectsFractionalIntegerAndUnknownFields() {
    var fractional = new HashMap<String, Object>(config(50));
    fractional.put("steps", 50.5);
    assertEquals(
        400, http.postForEntity("/api/run", fractional, Map.class).getStatusCode().value());
    var unknown = new HashMap<String, Object>(config(50));
    unknown.put("feeBPSS", 1);
    assertEquals(400, http.postForEntity("/api/run", unknown, Map.class).getStatusCode().value());
  }

  @Test
  void concurrentReadersAndControlsSeeOnlyReconciledSnapshots() throws Exception {
    http.postForEntity("/api/run", config(1000), Map.class);
    try (var pool = java.util.concurrent.Executors.newVirtualThreadPerTaskExecutor()) {
      var tasks = new java.util.ArrayList<java.util.concurrent.Future<?>>();
      for (int i = 0; i < 40; i++) {
        final int n = i;
        tasks.add(
            pool.submit(
                () -> {
                  if (n % 5 == 0) {
                    var response =
                        http.postForEntity(
                            "/api/control",
                            Map.of("action", n % 2 == 0 ? "pause" : "resume"),
                            Map.class);
                    assertTrue(
                        response.getStatusCode().value() == 200
                            || response.getStatusCode().value() == 400);
                  }
                  var body = http.getForObject("/api/state", Map.class);
                  var snap = (Map<?, ?>) body.get("snapshot");
                  long cash = ((Number) snap.get("cash")).longValue(),
                      inventory = ((Number) snap.get("inventory")).longValue();
                  assertTrue(cash >= 0 && inventory >= 0 && inventory <= 200);
                  long pnl = ((Number) snap.get("equity")).longValue() - 1500000;
                  assertEquals(
                      pnl,
                      ((Number) snap.get("realizedPnl")).longValue()
                          + ((Number) snap.get("unrealizedPnl")).longValue()
                          - ((Number) snap.get("fees")).longValue());
                }));
      }
      for (var future : tasks) future.get(10, java.util.concurrent.TimeUnit.SECONDS);
    }
  }
}
