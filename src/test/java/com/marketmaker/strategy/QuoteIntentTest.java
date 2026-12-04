package com.marketmaker.strategy;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class QuoteIntentTest {
  @Test
  void validatesEachSideAndAdaptsLegacyQuotes() {
    assertEquals(new QuoteIntent(98L, 2, 102L, 2), QuoteIntent.from(new Quote(98, 102, 2)));
    assertDoesNotThrow(() -> new QuoteIntent(null, 0, 102L, 1));
    assertDoesNotThrow(() -> new QuoteIntent(98L, 1, null, 0));
    assertThrows(IllegalArgumentException.class, () -> new QuoteIntent(null, 1, null, 0));
    assertThrows(IllegalArgumentException.class, () -> new QuoteIntent(98L, 0, null, 0));
    assertThrows(IllegalArgumentException.class, () -> new QuoteIntent(102L, 1, 102L, 1));
  }
}
