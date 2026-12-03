package com.marketmaker.domain;
import java.util.Objects;
/** A market order uses price zero; limit prices and quantities are positive integer units. */
public record
    Order(String id, String owner, Side side, long price, long quantity, boolean market, long expiresAt) {
  public Order {
    if (id == null || id.isBlank() || owner == null || owner.isBlank())
      throw new IllegalArgumentException("identity");
    Objects.requireNonNull(side);
    if (quantity <= 0 || (market ? price != 0 : price <= 0) || expiresAt < 0)
      throw new IllegalArgumentException("order bounds");
    if (!market)
      Math.multiplyExact(price, quantity);
  }
  public static Order limit(String id, String owner, Side side, long price, long qty, long expiry) {
    return new Order(id, owner, side, price, qty, false, expiry);
  }
  public static Order market(String id, String owner, Side side, long qty) {
    return new Order(id, owner, side, 0, qty, true, Long.MAX_VALUE);
  }
}
