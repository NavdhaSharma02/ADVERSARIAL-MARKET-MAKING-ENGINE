package com.marketmaker;
import com.marketmaker.simulation.*;
import org.openjdk.jmh.annotations.*;
import java.util.concurrent.TimeUnit;
@State(Scope.Thread)
@BenchmarkMode(Mode.AverageTime)
@OutputTimeUnit(TimeUnit.MICROSECONDS)
public class SimulationBenchmark {
 @Benchmark public Object completeSimulation() {
   return new Simulator(new SimulationConfig(777,100,"ADAPTIVE","MIXED",2,1,2.0,30,true)).run();
 }
}
