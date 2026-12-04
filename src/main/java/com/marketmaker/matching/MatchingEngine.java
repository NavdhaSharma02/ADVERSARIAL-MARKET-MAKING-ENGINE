package com.marketmaker.matching;

import com.marketmaker.adapter.ExchangeAdapter;
import com.marketmaker.domain.*;
import com.marketmaker.orderbook.OrderBook;
import java.util.List;

/** In-memory implementation of the exchange boundary; all matching policy lives in OrderBook. */
public final class MatchingEngine implements ExchangeAdapter {
  private final OrderBook book;

  public MatchingEngine() {
    this(1, 1);
  }

  public MatchingEngine(long tickSize, long lotSize) {
    book = new OrderBook(tickSize, lotSize);
  }

  public OrderBook.Submission submit(Order order, long now) {
    return book.submit(order, now);
  }

  public boolean cancel(String id, String owner) {
    return book.cancel(id, owner);
  }

  public OrderBook.Submission amend(String id, String owner, Order replacement, long now) {
    return book.amend(id, owner, replacement, now);
  }

  public List<String> expire(long now) {
    return book.expire(now);
  }

  public List<OrderBook.Resting> orders() {
    return book.orders();
  }

  public List<OrderBook.Level> depth(Side side, int limit) {
    return book.depth(side, limit);
  }

  public long best(Side side) {
    return book.best(side);
  }

  @Override
  public Integer retainedOrderIdCount() {
    return book.retainedOrderIdCount();
  }

  public void verify() {
    book.verify();
  }
}
