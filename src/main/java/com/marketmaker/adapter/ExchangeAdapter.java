package com.marketmaker.adapter;

import com.marketmaker.domain.*;
import com.marketmaker.orderbook.OrderBook;
import java.util.List;

/**
 * Synchronous single-writer exchange port. Live integrations must reconcile asynchronous
 * acknowledgments.
 */
public interface ExchangeAdapter {
  OrderBook.Submission submit(Order order, long now);

  boolean cancel(String id, String owner);

  OrderBook.Submission amend(String id, String owner, Order replacement, long now);

  List<String> expire(long now);

  List<OrderBook.Resting> orders();

  List<OrderBook.Level> depth(Side side, int limit);

  long best(Side side);

  /** Optional local diagnostic; remote exchanges may not expose retained identity counts. */
  default Integer retainedOrderIdCount() {
    return null;
  }

  void verify();
}
