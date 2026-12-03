package com.marketmaker.accounting;
import com.marketmaker.domain.*;
import java.util.*;
/** Long-only average-cost ledger. Cost basis excludes fees; fees are reported separately. */
public final class Ledger {
  public record Fill(String id, Side side, long price, long quantity, long fee) {
    public Fill {
      if (id == null || id.isBlank() || side == null || price <= 0 || quantity <= 0 || fee < 0)
        throw new IllegalArgumentException("fill");
      Math.multiplyExact(price, quantity);
    }
  }
  private final long initialEquity;
  private long cash, inventory, costBasis, realized, fees;
  private final Map<String, Fill> applied = new HashMap<>();
  public Ledger(long cash, long inventory, long initialPrice) {
    if (cash < 0 || inventory < 0 || initialPrice <= 0)
      throw new IllegalArgumentException("initial balances");
    this.cash = cash;
    this.inventory = inventory;
    costBasis = Money.notional(initialPrice, inventory);
    initialEquity = Math.addExact(cash, costBasis);
  }
  public boolean apply(Fill fill) {
    Fill prior = applied.get(fill.id());
    if (prior != null) {
      if (!prior.equals(fill))
        throw new IllegalArgumentException("conflicting execution id");
      return false;
    }
    long value = Money.notional(fill.price(), fill.quantity());
    long nextCash, nextInventory, nextCost, nextRealized = realized,
                                            nextFees = Math.addExact(fees, fill.fee());
    if (fill.side() == Side.BUY) {
      nextCash = Math.subtractExact(cash, Math.addExact(value, fill.fee()));
      nextInventory = Math.addExact(inventory, fill.quantity());
      nextCost = Math.addExact(costBasis, value);
    } else {
      if (fill.quantity() > inventory)
        throw new IllegalArgumentException("short sale");
      long allocated = Money.proRata(costBasis, fill.quantity(), inventory);
      nextCash = Math.addExact(cash, Math.subtractExact(value, fill.fee()));
      nextInventory = inventory - fill.quantity();
      nextCost = costBasis - allocated;
      nextRealized = Math.addExact(realized, Math.subtractExact(value, allocated));
    }
    if (nextCash < 0)
      throw new IllegalArgumentException("insufficient cash");
    cash = nextCash;
    inventory = nextInventory;
    costBasis = nextCost;
    realized = nextRealized;
    fees = nextFees;
    applied.put(fill.id(), fill);
    return true;
  }
  public long cash() {
    return cash;
  }
  public long inventory() {
    return inventory;
  }
  public long costBasis() {
    return costBasis;
  }
  public long realizedPnl() {
    return realized;
  }
  public long fees() {
    return fees;
  }
  public long initialEquity() {
    return initialEquity;
  }
  public long equity(long mid) {
    if (mid <= 0)
      throw new IllegalArgumentException("mark price");
    return Math.addExact(cash, Money.notional(mid, inventory));
  }
  public long unrealizedPnl(long mid) {
    if (mid <= 0)
      throw new IllegalArgumentException("mark price");
    return Math.subtractExact(Money.notional(mid, inventory), costBasis);
  }
  public int executionCount() {
    return applied.size();
  }
  public void verify(long mid) {
    if (cash < 0 || inventory < 0 || costBasis < 0 || (inventory == 0 && costBasis != 0))
      throw new IllegalStateException("ledger balance invariant");
    long pnl = Math.subtractExact(Math.addExact(realized, unrealizedPnl(mid)), fees);
    if (Math.subtractExact(equity(mid), initialEquity) != pnl)
      throw new IllegalStateException("P&L reconciliation");
  }
}
