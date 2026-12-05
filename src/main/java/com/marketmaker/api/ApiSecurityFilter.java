package com.marketmaker.api;

import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Arrays;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

/** Rejects requests before Spring binds a JSON body or dispatches a controller. */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public final class ApiSecurityFilter implements Filter {
  static final int MAX_BODY_BYTES = 8192;
  private final boolean hosted = hosted();
  private final String authorization;

  // One shared budget per engine. Forwarded client headers cannot create new buckets.
  private final Bucket requests = new Bucket(24, 4);
  private final Bucket mutations = new Bucket(6, 0.5);

  public ApiSecurityFilter() {
    String token = System.getenv("AMME_API_TOKEN");
    if (hosted && (token == null || !token.matches("[A-Za-z0-9_-]{32,256}"))) {
      throw new IllegalStateException("Hosted mode requires a valid AMME_API_TOKEN");
    }
    authorization = token == null || token.isBlank() ? null : "Bearer " + token;
  }

  static boolean hosted() {
    return "true".equalsIgnoreCase(System.getenv("AMME_HOSTED_PRODUCTION"))
        || System.getenv("RAILWAY_ENVIRONMENT") != null
        || System.getenv("RAILWAY_ENVIRONMENT_ID") != null
        || Arrays.asList(System.getenv().getOrDefault("SPRING_PROFILES_ACTIVE", "").split(","))
            .contains("prod");
  }

  @Override
  public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
      throws IOException, ServletException {
    var req = (HttpServletRequest) request;
    var res = (HttpServletResponse) response;
    String path = req.getRequestURI().substring(req.getContextPath().length());
    // Reject alternate API path spellings in hosted mode to keep the exception exact.
    if (hosted && (path.indexOf('%') >= 0 || path.indexOf(';') >= 0)) {
      res.setStatus(400);
      return;
    }
    if (authorization == null ||
        (path.equals("/api/health") && ("GET".equals(req.getMethod()) || "HEAD".equals(req.getMethod())))) {
      chain.doFilter(request, response);
      return;
    }
    res.setHeader("Cache-Control", "no-store");
    if (!matches(req.getHeader("Authorization"))) {
      res.setHeader("WWW-Authenticate", "Bearer");
      res.setStatus(401);
      return;
    }
    boolean write = "POST".equals(req.getMethod());
    if (hosted && (!requests.take() || (write && !mutations.take()))) {
      res.setHeader("Retry-After", "2");
      res.setStatus(429);
      return;
    }
    if (hosted && write) {
      long length = req.getContentLengthLong();
      if (length < 0 || length > MAX_BODY_BYTES || req.getHeader("Transfer-Encoding") != null) {
        res.setStatus(length > MAX_BODY_BYTES ? 413 : 411);
        return;
      }
    }
    chain.doFilter(request, response);
  }

  private boolean matches(String value) {
    return value != null && MessageDigest.isEqual(
        authorization.getBytes(StandardCharsets.UTF_8), value.getBytes(StandardCharsets.UTF_8));
  }

  private static final class Bucket {
    private final int capacity;
    private final double refill;
    private double tokens;
    private long last = System.nanoTime();

    Bucket(int capacity, double refill) {
      this.capacity = capacity;
      this.refill = refill;
      tokens = capacity;
    }

    synchronized boolean take() {
      long now = System.nanoTime();
      tokens = Math.min(capacity, tokens + (now - last) / 1e9 * refill);
      last = now;
      if (tokens < 1) return false;
      tokens--;
      return true;
    }
  }
}
