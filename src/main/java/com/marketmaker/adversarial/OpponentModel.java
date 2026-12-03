package com.marketmaker.adversarial;

import com.marketmaker.domain.Side;
import java.util.SplittableRandom;

/**
 * Seven required opposing roles and two additional policies. Fair value is confined to this
 * environment-side model.
 */
public final class OpponentModel {
  public enum Behavior {
    NOISE,
    INFORMED,
    MOMENTUM,
    CONTRARIAN,
    SWEEPER,
    COMPETING_MARKET_MAKER,
    REGIME_SWITCHER,
    SPOOFER,
    QUOTE_STUFFER
  }

  public record Flow(Behavior behavior, Side side, long quantity, boolean spoof, boolean burst) {}

  private OpponentModel() {}

  public static Flow next(
      SplittableRandom random,
      String regime,
      int step,
      int liquidity,
      double fair,
      long mid,
      double trend) {
    Behavior b =
        switch (regime) {
          case "TOXIC" -> random.nextDouble() < .8 ? Behavior.INFORMED : Behavior.NOISE;
          case "AGGRESSIVE" -> random.nextBoolean() ? Behavior.SWEEPER : Behavior.QUOTE_STUFFER;
          case "TRENDING" -> Behavior.MOMENTUM;
          case "MEAN_REVERTING" -> Behavior.CONTRARIAN;
          case "MIXED" -> Behavior.values()[(step / 80) % Behavior.values().length];
          default -> Behavior.NOISE;
        };
    return dispatch(random, b, step, liquidity, fair, mid, trend, 1);
  }

  public static Flow next(
      SplittableRandom random,
      OpponentConfig config,
      String regime,
      int step,
      int liquidity,
      double fair,
      long mid,
      double trend) {
    if (config.weights().isEmpty()) {
      Flow f = next(random, regime, step, liquidity, fair, mid, trend);
      return new Flow(
          f.behavior(),
          f.side(),
          Math.max(1, Math.round(f.quantity() * config.quantityMultiplier())),
          f.spoof(),
          f.burst());
    }
    double total = 0;
    for (Behavior b : Behavior.values()) total += config.weights().getOrDefault(b, 0.0);
    double draw = random.nextDouble() * total;
    Behavior chosen = Behavior.NOISE;
    for (Behavior b : Behavior.values()) {
      draw -= config.weights().getOrDefault(b, 0.0);
      if (draw < 0) {
        chosen = b;
        break;
      }
    }
    return dispatch(random, chosen, step, liquidity, fair, mid, trend, config.quantityMultiplier());
  }

  private static Flow dispatch(
      SplittableRandom random,
      Behavior behavior,
      int step,
      int liquidity,
      double fair,
      long mid,
      double trend,
      double multiplier) {
    if (behavior != Behavior.REGIME_SWITCHER)
      return generate(random, behavior, liquidity, fair, mid, trend, multiplier);
    Behavior effective =
        switch ((step / 25) % 3) {
          case 0 -> Behavior.NOISE;
          case 1 -> Behavior.MOMENTUM;
          default -> Behavior.INFORMED;
        };
    Flow f = generate(random, effective, liquidity, fair, mid, trend, multiplier);
    return new Flow(Behavior.REGIME_SWITCHER, f.side(), f.quantity(), false, false);
  }

  private static Flow generate(
      SplittableRandom random,
      Behavior b,
      int liquidity,
      double fair,
      long mid,
      double trend,
      double multiplier) {
    boolean buy = random.nextBoolean();
    if (b == Behavior.INFORMED && fair != mid) buy = fair > mid;
    if (b == Behavior.MOMENTUM && trend != 0) buy = trend > 0;
    if (b == Behavior.CONTRARIAN && mid != 10000) buy = mid < 10000;
    long qty = 1 + random.nextInt(Math.max(2, liquidity));
    if (b == Behavior.SWEEPER) qty *= 4;
    if (b == Behavior.INFORMED) qty *= 2;
    return new Flow(
        b,
        buy ? Side.BUY : Side.SELL,
        Math.max(1, Math.round(qty * multiplier)),
        b == Behavior.SPOOFER,
        b == Behavior.QUOTE_STUFFER);
  }
}
