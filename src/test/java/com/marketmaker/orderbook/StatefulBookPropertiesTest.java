package com.marketmaker.orderbook;

import static org.junit.jupiter.api.Assertions.*;

import com.marketmaker.domain.*;
import java.util.*;
import net.jqwik.api.*;
import net.jqwik.api.constraints.*;

class StatefulBookPropertiesTest {
  private record Expected(long quantity, long expiry) {}

  @Property(tries = 100, seed = "20261207")
  void randomCancelExpirePartialDuplicateSequences(
      @ForAll @Size(min = 1, max = 80) List<@IntRange(min = 0, max = 1000) Integer> inputs) {
    var book = new OrderBook();
    var oracle = new LinkedHashMap<String, Expected>();
    var all = new ArrayList<String>();
    var executions = new HashSet<String>();
    long now = 0;
    int id = 0;
    for (int value : inputs) {
      now++;
      final long time = now;
      var expired =
          oracle.entrySet().stream()
              .filter(e -> e.getValue().expiry() <= time)
              .map(Map.Entry::getKey)
              .toList();
      assertEquals(expired, book.expire(now));
      expired.forEach(oracle::remove);
      int action = value % 5;
      long qty = 1 + value % 17;
      if (action == 0 || all.isEmpty()) {
        String key = "s" + (id++);
        book.submit(Order.limit(key, "S", Side.SELL, 100, qty, now + 4), now);
        oracle.put(key, new Expected(qty, now + 4));
        all.add(key);
      } else if (action == 1) {
        String key = all.get(value % all.size());
        assertEquals(oracle.remove(key) != null, book.cancel(key, "S"));
      } else if (action == 2) {
        var actual = book.submit(Order.market("t" + (id++), "T", Side.BUY, qty), now);
        long left = qty;
        int index = 0;
        for (var it = oracle.entrySet().iterator(); it.hasNext() && left > 0; ) {
          var e = it.next();
          long fill = Math.min(left, e.getValue().quantity());
          var execution = actual.executions().get(index++);
          assertEquals(e.getKey(), execution.makerOrderId());
          assertEquals(fill, execution.quantity());
          assertEquals(100, execution.price());
          assertTrue(executions.add(execution.id()));
          left -= fill;
          if (fill == e.getValue().quantity()) it.remove();
          else e.setValue(new Expected(e.getValue().quantity() - fill, e.getValue().expiry()));
        }
        assertEquals(index, actual.executions().size());
        assertEquals(left, actual.remaining());
      } else if (action == 3) {
        String duplicate = all.get(value % all.size());
        assertThrows(
            IllegalArgumentException.class,
            () -> book.submit(Order.limit(duplicate, "S", Side.SELL, 100, 1, 1000), time));
      } else
        assertThrows(
            IllegalArgumentException.class,
            () -> Order.limit("invalid", "S", Side.SELL, 100, 0, 1000));
      assertEquals(
          oracle.values().stream().mapToLong(Expected::quantity).sum(),
          book.orders().stream().mapToLong(OrderBook.Resting::remaining).sum());
      assertEquals(
          new ArrayList<>(oracle.keySet()),
          book.orders().stream().map(e -> e.order().id()).toList());
      book.verify();
    }
  }
}
