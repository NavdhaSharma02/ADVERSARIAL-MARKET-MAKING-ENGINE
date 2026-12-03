package com.marketmaker.execution;
import com.marketmaker.accounting.Ledger;
import com.marketmaker.domain.*;
import com.marketmaker.risk.RiskManager;
import java.util.*;
/** Applies owned executions exactly once to accounting and reservations. Single-writer coordinator. */
public final class FillProcessor {
  private final String owner;
  private final Ledger ledger;
  private final RiskManager risk;
  private final int feeBps;
  private final Map<String, Execution> applied = new HashMap<>();
  public FillProcessor(String owner, Ledger ledger, RiskManager risk, int feeBps) {
    this.owner = Objects.requireNonNull(owner);
    this.ledger = Objects.requireNonNull(ledger);
    this.risk = Objects.requireNonNull(risk);
    if (feeBps < 0 || feeBps > 10000)
      throw new IllegalArgumentException("fee");
    this.feeBps = feeBps;
  }
  /** Returns the owned side when newly applied, empty for other participants or exact duplicate delivery. */
  public Optional<Side> apply(Execution e) {
    boolean maker = e.makerOwner().equals(owner), taker = e.takerOwner().equals(owner);
    if (!maker && !taker)
      return Optional.empty();
    if (maker && taker)
      throw new IllegalStateException("self execution");
    Execution previous = applied.get(e.id());
    if (previous != null) {
      if (!previous.equals(e))
        throw new IllegalArgumentException("conflicting execution id");
      return Optional.empty();
    }
    String orderId = maker ? e.makerOrderId() : e.takerOrderId();
    Side side = maker ? e.takerSide().opposite() : e.takerSide();
    var reservation = risk.reservations()
                          .stream()
                          .filter(r -> r.id().equals(orderId))
                          .findFirst()
                          .orElseThrow(() -> new IllegalStateException("unreserved execution"));
    if (reservation.side() != side || e.quantity() <= 0 || e.quantity() > reservation.quantity()
        || (side == Side.BUY ? e.price() > reservation.price() : e.price() < reservation.price()))
      throw new IllegalStateException("execution violates reservation");
    long fee = Money.fee(Money.notional(e.price(), e.quantity()), feeBps);
    if (!ledger.apply(new Ledger.Fill(e.id(), side, e.price(), e.quantity(), fee)))
      throw new IllegalStateException("ledger/coordinator delivery mismatch");
    risk.filled(orderId, e.quantity());
    applied.put(e.id(), e);
    return Optional.of(side);
  }
}
