package com.marketmaker.simulation;

import com.marketmaker.domain.Side;

final class PersistentLiquidityPolicy {
  private PersistentLiquidityPolicy() {}

  static long targetPrice(long center, Side side, int level) {
    long offset = 2 + level * 3;
    return side == Side.BUY ? Math.max(1, center - offset) : center + offset;
  }

  static boolean cancel(
      MarketModelOptions options,
      long seed,
      long step,
      String id,
      long price,
      Side side,
      long center) {
    long nearest = Long.MAX_VALUE;
    for (int level = 0; level < 5; level++) {
      nearest = Math.min(nearest, Math.abs(price - targetPrice(center, side, level)));
    }
    return nearest > options.repricingTicks()
        || draw(seed, step, Long.parseLong(id.substring(1))) < options.cancellationProbability();
  }

  static double draw(long seed, long step, long key) {
    long bits = seed ^ (step * 0x9E3779B97F4A7C15L) ^ (key * 0xD1B54A32D192ED03L);
    bits = (bits ^ (bits >>> 30)) * 0xBF58476D1CE4E5B9L;
    bits = (bits ^ (bits >>> 27)) * 0x94D049BB133111EBL;
    return ((bits ^ (bits >>> 31)) >>> 11) * 0x1.0p-53;
  }
}
