package com.marketmaker;

import com.marketmaker.simulation.*;
import java.util.concurrent.TimeUnit;
import org.openjdk.jmh.annotations.*;

@State(Scope.Thread)
@BenchmarkMode(Mode.AverageTime)
@OutputTimeUnit(TimeUnit.MICROSECONDS)
public class SimulationBenchmark {
  @Benchmark
  public Object ledgerRoundTrip() {
    var l = new com.marketmaker.accounting.Ledger(100000, 0, 100);
    l.apply(
        new com.marketmaker.accounting.Ledger.Fill(
            "b", com.marketmaker.domain.Side.BUY, 99, 10, 1));
    l.apply(
        new com.marketmaker.accounting.Ledger.Fill(
            "s", com.marketmaker.domain.Side.SELL, 101, 10, 1));
    return l;
  }

  @Benchmark
  public Object fifoMatch() {
    var b = new com.marketmaker.orderbook.OrderBook();
    b.submit(
        com.marketmaker.domain.Order.limit(
            "s", "S", com.marketmaker.domain.Side.SELL, 100, 10, 100),
        0);
    return b.submit(
        com.marketmaker.domain.Order.market("b", "B", com.marketmaker.domain.Side.BUY, 5), 1);
  }

  @Benchmark
  public Object completeSimulation() {
    return new Simulator(new SimulationConfig(777, 100, "ADAPTIVE", "MIXED", 2, 1, 2.0, 30, true))
        .run();
  }
}
