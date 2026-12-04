package com.marketmaker.analytics;

import static java.lang.Math.*;

import com.marketmaker.domain.Side;
import java.util.HashMap;
import java.util.Map;

/** Observes chronological revaluations and settled fills. It cannot authorize or settle orders. */
public final class PnlAttributionTracker {
  private final long initialInventory;
  private final long initialReference2;
  private final long initialEquity2;
  private final Map<String, FillAttribution> fills = new HashMap<>();
  private long cash;
  private long inventory;
  private long reference2;
  private long edge2;
  private long carry2;
  private long fees2;

  public PnlAttributionTracker(long initialCash, long initialInventory, long initialReference2) {
    if (initialCash < 0 || initialInventory < 0 || initialReference2 <= 0) {
      throw new IllegalArgumentException("invalid initial attribution state");
    }
    this.cash = initialCash;
    this.inventory = this.initialInventory = initialInventory;
    this.reference2 = this.initialReference2 = initialReference2;
    initialEquity2 = equity2(initialCash, initialInventory, initialReference2);
  }

  private static long equity2(long cash, long inventory, long mark2) {
    return addExact(multiplyExact(cash, 2), multiplyExact(inventory, mark2));
  }

  public void onReferenceChange(long newReference2) {
    if (newReference2 <= 0) throw new IllegalArgumentException("invalid reference");
    if (newReference2 == reference2) return;
    long nextCarry2 =
        addExact(carry2, multiplyExact(inventory, subtractExact(newReference2, reference2)));
    equity2(cash, inventory, newReference2);
    carry2 = nextCarry2;
    reference2 = newReference2;
  }

  public void onFill(String executionId, Side side, long price, long quantity, long fee) {
    if (executionId == null
        || executionId.isBlank()
        || side == null
        || price <= 0
        || quantity <= 0
        || fee < 0) {
      throw new IllegalArgumentException("invalid attributed fill");
    }
    FillAttribution prior = fills.get(executionId);
    if (prior != null) {
      if (prior.side() != side
          || prior.price() != price
          || prior.quantity() != quantity
          || prior.fee() != fee) throw new IllegalArgumentException("conflicting execution ID");
      return;
    }

    long signedQuantity = side == Side.BUY ? quantity : -quantity;
    long nextCash = subtractExact(subtractExact(cash, multiplyExact(price, signedQuantity)), fee);
    long nextInventory = addExact(inventory, signedQuantity);
    if (nextCash < 0 || nextInventory < 0) throw new IllegalArgumentException("unfunded fill");
    long fillEdge2 =
        multiplyExact(signedQuantity, subtractExact(reference2, multiplyExact(price, 2)));
    long nextEdge2 = addExact(edge2, fillEdge2);
    long nextFees2 = addExact(fees2, multiplyExact(fee, 2));
    equity2(nextCash, nextInventory, reference2);
    fills.put(
        executionId,
        new FillAttribution(executionId, side, price, quantity, fee, reference2, fillEdge2));
    cash = nextCash;
    inventory = nextInventory;
    edge2 = nextEdge2;
    fees2 = nextFees2;
  }

  public AttributionSnapshot snapshot() {
    long marked = equity2(cash, inventory, reference2);
    long net = subtractExact(marked, initialEquity2);
    long funded = multiplyExact(initialInventory, subtractExact(reference2, initialReference2));
    long active = subtractExact(carry2, funded);
    long residual = subtractExact(net, subtractExact(addExact(edge2, carry2), fees2));
    return new AttributionSnapshot(
        initialEquity2,
        marked,
        cash,
        inventory,
        reference2,
        edge2,
        carry2,
        fees2,
        net,
        funded,
        active,
        subtractExact(net, funded),
        residual,
        multiplyExact(inventory, reference2 % 2));
  }

  public void verify(long ledgerCash, long ledgerInventory) {
    if (ledgerCash != cash || ledgerInventory != inventory || snapshot().residual2() != 0) {
      throw new IllegalStateException("P&L attribution does not reconcile with the ledger");
    }
  }
}
