"use client";

import { useEffect, useState } from "react";
import { executionCentsPerFilledUnit, selectedKeyByCase } from "../lib/types";

type Attribution = {
  referencePolicy: string;
  initialEquity2: string;
  finalEquity2: string;
  executionEdge2: string;
  fundedInventoryCarry2: string;
  activeInventoryCarry2: string;
  fees2: string;
  netPnl2: string;
  reconciliationResidual2: string;
  referenceAgeSteps: number;
  missingReferenceCount: number;
  censoredMarkoutCount: number;
};

export type PhaseTwoDiagnostics = {
  version: string;
  publicAttribution: Attribution;
  exogenousAttribution: Attribution;
  reference: { valid: boolean; source: string; observedStep: number };
  observationSequence: number;
  quoteIntent: {
    bidPrice: number | null;
    bidQuantity: number;
    askPrice: number | null;
    askQuantity: number;
  };
  quoteIntentStep: number;
  quoteReasons?: { bid: string; ask: string };
  workingQuoteAges: { orderId: string; side: string; ageSteps: number }[];
  retainedQuotes: number;
  bidHeuristicRisk: number;
  askHeuristicRisk: number;
  bidEstimatedAdverseCents: number;
  askEstimatedAdverseCents: number;
};

type Group = {
  meanExogenousPnl2: number;
  meanPublicPnl2: number;
  meanNetExecution2: number;
  meanPublicNetExecution2?: number | null;
  filledVolume?: number | null;
  runs?: number | null;
};
type Pair = {
  mean2: number;
  interval95: number[];
  byRegime: Record<string, number>;
  byMarket: Record<string, number>;
};
type Stage = {
  name: string;
  policies: Record<string, Group>;
  paired?: Record<string, Pair>;
  distributions?: Record<string, number[]>;
};
type Publication = {
  stages: Stage[];
  decision: string;
  estimatorDiagnostics?: { description: string; buckets: { bucket: string; fillCount: number;
    seedCount: number; meanSeedSelectionCents: number; meanSeedPredictionCents: number;
    selectionInterval95Cents: number[] }[] };
  systems?: Record<string, {
    stepsPerRun: number;
    medianStepsPerSecond: number;
    medianSubmissions: number;
    medianOpposingArrivals?: number;
    medianP99Nanos?: number;
  }>;
};

export function doubledCentMoney(figure: string) {
  const value = BigInt(figure);
  const units = value < BigInt(0) ? -value : value;
  const fractional = (units % BigInt(200)) * BigInt(5);
  return `${value < BigInt(0) ? "−" : ""}${(units / BigInt(200)).toLocaleString("en-US")}.${fractional.toString().padStart(3, "0")}`;
}

export function AttributionPanel({ data }: { data?: PhaseTwoDiagnostics }) {
  const [channel, setChannel] = useState<"public" | "exogenous">("public");
  if (!data) return <p className="insight">Attribution becomes available when a simulation starts.</p>;
  const metric = channel === "public" ? data.publicAttribution : data.exogenousAttribution;
  const parts = [
    { label: "Execution edge", value: BigInt(metric.executionEdge2) },
    { label: "Funded inventory", value: BigInt(metric.fundedInventoryCarry2) },
    { label: "Active inventory", value: BigInt(metric.activeInventoryCarry2) },
    { label: "Fees", value: -BigInt(metric.fees2) },
  ];
  let running = BigInt(0);
  const bars = parts.map((part) => {
    const start = running;
    running += part.value;
    return { ...part, start: Number(start), end: Number(running) };
  });
  const floor = Math.min(0, ...bars.flatMap((bar) => [bar.start, bar.end]));
  const ceiling = Math.max(0, ...bars.flatMap((bar) => [bar.start, bar.end]));
  const width = ceiling - floor || 1;
  return (
    <section className="panel phase-two">
      <h2>Exact P&amp;L attribution</h2>
      <label>
        Valuation reference
        <select value={channel} onChange={(event) => setChannel(event.target.value as typeof channel)}>
          <option value="public">Observable public midpoint</option>
          <option value="exogenous">Offline exogenous reference</option>
        </select>
      </label>
      <dl>
        <div><dt>Initial equity</dt><dd>{doubledCentMoney(metric.initialEquity2)}</dd></div>
        <div><dt>Marked equity</dt><dd>{doubledCentMoney(metric.finalEquity2)}</dd></div>
        <div><dt>Net P&amp;L</dt><dd>{doubledCentMoney(metric.netPnl2)}</dd></div>
        <div><dt>Reconciliation residual</dt><dd>{doubledCentMoney(metric.reconciliationResidual2)}</dd></div>
      </dl>
      <div aria-label="Attribution waterfall">
        {bars.map((bar) => (
          <div className="attribution-row" key={bar.label}>
            <span>{bar.label}</span>
            <div className="attribution-track" aria-hidden="true">
              <span className={bar.value < BigInt(0) ? "loss" : "gain"}
                style={{ left: `${100 * (Math.min(bar.start, bar.end) - floor) / width}%`,
                  width: `${100 * Math.abs(bar.end - bar.start) / width}%` }} />
            </div>
            <strong>{doubledCentMoney(bar.value.toString())}</strong>
          </div>
        ))}
      </div>
      <p>Public mark {data.reference.valid ? "fresh" : "carried forward"} at step {data.reference.observedStep}.
        {" "}Age {data.publicAttribution.referenceAgeSteps} steps.
        {" "}Censored economic labels {metric.censoredMarkoutCount}.</p>
    </section>
  );
}

export function QuoteReferencePanel({ data }: { data?: PhaseTwoDiagnostics }) {
  if (!data) return null;
  return (
    <section className="panel phase-two">
      <h2>Quote decision and reference</h2>
      <dl>
        <div><dt>Bid intention</dt><dd>{data.quoteIntent.bidPrice ?? "Omitted"} · {data.quoteIntent.bidQuantity} units</dd></div>
        <div><dt>Ask intention</dt><dd>{data.quoteIntent.askPrice ?? "Omitted"} · {data.quoteIntent.askQuantity} units</dd></div>
        <div><dt>Intent step</dt><dd>{data.quoteIntentStep}</dd></div>
        <div><dt>Observation sequence</dt><dd>{data.observationSequence}</dd></div>
        <div><dt>Reference age</dt><dd>{data.publicAttribution.referenceAgeSteps} steps</dd></div>
        <div><dt>Reference source</dt><dd>{data.reference.source}</dd></div>
        <div><dt>Queue retentions</dt><dd>{data.retainedQuotes}</dd></div>
        <div><dt>Bid side</dt><dd>{data.quoteReasons?.bid ?? "Unavailable"}</dd></div>
        <div><dt>Ask side</dt><dd>{data.quoteReasons?.ask ?? "Unavailable"}</dd></div>
        {data.workingQuoteAges?.map((order) => <div key={order.orderId}>
          <dt>{order.side} {order.orderId} age</dt><dd>{order.ageSteps} steps</dd>
        </div>)}
      </dl>
    </section>
  );
}

export function DirectionalPanel({ data, summary }: {
  data?: PhaseTwoDiagnostics;
  summary?: Record<string, unknown> | null;
}) {
  if (!data) return null;
  const counts = summary?.economicMarkouts as { side: string; horizon: number; matured: number;
    censored: Record<string, number> }[] | undefined;
  const estimator = summary?.empiricalEstimator as { side: string; index: number; count: number;
    sideCount: number; predictionCents: number }[] | undefined;
  const outcomes = summary?.directionalMarkoutDiagnostics as { axis: string; bucket: string;
    fills: number; meanSelectionCents: number; medianSelectionCents: number;
    meanPredictedAdverseCents: number }[] | undefined;
  const detection = summary?.detection as { truePositives: number; falsePositives: number;
    trueNegatives: number; falseNegatives: number; positiveLabel: string } | undefined;
  return (
    <section className="panel phase-two">
      <h2>Directional defense and markout eligibility</h2>
      <dl>
        <div><dt>Bid / ask heuristic scores</dt><dd>{data.bidHeuristicRisk.toFixed(3)} / {data.askHeuristicRisk.toFixed(3)}</dd></div>
        <div><dt>Buy / sell expected adverse cost</dt><dd>{data.bidEstimatedAdverseCents.toFixed(3)} / {data.askEstimatedAdverseCents.toFixed(3)} cents</dd></div>
        {["BUY", "SELL"].map((side) => {
          const count = estimator?.find((entry) => entry.side === side)?.sideCount;
          return <div key={side}><dt>{side} estimator</dt><dd>{count === undefined ? "Unavailable" : count < 20 ? `Warm-up · ${count}/20` : `Active · ${count} observations`}</dd></div>;
        })}
      </dl>
      <div className="table-wrap" tabIndex={0} role="region" aria-label="Markout censoring table">
        <table><thead><tr><th>Side</th><th>Horizon</th><th>Eligible</th><th>Censoring</th></tr></thead>
          <tbody>{counts?.map((row) => <tr key={`${row.side}${row.horizon}`}>
            <td>{row.side}</td><td>{row.horizon}</td><td>{row.matured}</td>
            <td>{Object.entries(row.censored).map(([name, count]) => `${name}: ${count}`).join(", ") || "None"}</td>
          </tr>)}</tbody>
        </table>
      </div>
      <h3>Ten-step selection markouts</h3>
      <div className="table-wrap" tabIndex={0} role="region" aria-label="Selection markout diagnostics">
        <table><thead><tr><th>Dimension</th><th>Bucket</th><th>Fills</th><th>Mean cents</th><th>Median cents</th><th>Predicted cost</th></tr></thead>
          <tbody>{outcomes?.map((row) => <tr key={`${row.axis}-${row.bucket}`}>
            <td>{row.axis}</td><td>{row.bucket}</td><td>{row.fills}</td>
            <td>{row.meanSelectionCents?.toFixed(3) ?? "—"}</td>
            <td>{row.medianSelectionCents?.toFixed(3) ?? "—"}</td>
            <td>{row.meanPredictedAdverseCents?.toFixed(3) ?? "—"}</td>
          </tr>)}</tbody></table>
      </div>
      <h3>Estimator buckets</h3>
      <div className="table-wrap" tabIndex={0} role="region" aria-label="Empirical estimator buckets">
        <table><thead><tr><th>Side</th><th>Bucket</th><th>Eligible observations</th><th>Estimated cost, cents</th></tr></thead>
          <tbody>{estimator?.map((row) => <tr key={`${row.side}-${row.index}`}>
            <td>{row.side}</td><td>{row.index}</td><td>{row.count}</td>
            <td>{row.predictionCents.toFixed(3)}</td>
          </tr>)}</tbody></table>
      </div>
      {detection && <p>{detection.positiveLabel}. True positives {detection.truePositives},
        false positives {detection.falsePositives}, true negatives {detection.trueNegatives},
        false negatives {detection.falseNegatives}.</p>}
    </section>
  );
}

const currency = (value: number) => (value / 200).toFixed(2);

export function ExperimentPanel() {
  const [data, setData] = useState<Publication | null>(null);
  const [selected, setSelected] = useState("screening");
  useEffect(() => {
    const controller = new AbortController();
    fetch("/research/phase2.json", { signal: controller.signal })
      .then((response) => response.ok ? response.json() : null)
      .then(setData)
      .catch(() => {});
    return () => controller.abort();
  }, []);
  const stage = data?.stages.find((item) => item.name === selected) ?? data?.stages[0];
  return (
    <section className="panel phase-two">
      <h2>Saved Phase II experiments</h2>
      <p>{data?.decision ?? "No saved Phase II evaluation is available."}</p>
      {stage && <>
        <label>Experiment stage
          <select value={stage.name} onChange={(event) => setSelected(event.target.value)}>
            {data?.stages.map((item) => <option key={item.name}>{item.name}</option>)}
          </select>
        </label>
        <div className="table-wrap" tabIndex={0} role="region" aria-label="Saved strategy comparisons">
          <table>
            <thead><tr><th>Policy</th><th>Runs</th><th>Public P&amp;L</th><th>Exogenous P&amp;L</th><th>Public net execution (cents / filled unit)</th><th>Exogenous net execution (cents / filled unit)</th><th>Total filled quantity</th><th>Paired 95% CI</th></tr></thead>
            <tbody>{Object.entries(stage.policies).map(([name, row]) => <tr key={name}>
              <td>{name}</td><td>{row.runs}</td><td>{currency(row.meanPublicPnl2)}</td>
              <td>{currency(row.meanExogenousPnl2)}</td>
              <td>{executionCentsPerFilledUnit(row.meanPublicNetExecution2, row.runs, row.filledVolume)}</td>
              <td>{executionCentsPerFilledUnit(row.meanNetExecution2, row.runs, row.filledVolume)}</td>
              <td>{row.filledVolume ?? "Unavailable"}</td>
              <td>{stage.paired?.[name]?.interval95.map(currency).join(" to ") ?? "Unavailable"}</td>
            </tr>)}</tbody>
          </table>
        </div>
        {Object.entries(stage.paired ?? {}).map(([policy, pair]) => (
          <details key={policy}><summary>{policy} paired evidence</summary>
            <p>Mean P&amp;L difference {currency(pair.mean2)}. Regimes and models are shown in currency units.</p>
            <dl>{[...Object.entries(pair.byRegime), ...Object.entries(pair.byMarket)].map(([name, value]) =>
              <div key={name}><dt>{name}</dt><dd>{currency(value)}</dd></div>)}</dl>
            {stage.distributions?.[policy] && <p>5th / 25th / median / 75th / 95th P&amp;L percentiles:
              {" "}{stage.distributions[policy].map(currency).join(" / ")}</p>}
          </details>
        ))}
      </>}
      {data && <aside className="notice"><strong>Historical Phase II decision: RETAIN_CONTROL.</strong> Both candidates improved paired portfolio P&amp;L, but failed the predeclared absolute public execution-contribution floor. The separate Phase III evaluation is reported below.</aside>}
      {data?.systems && <div className="table-wrap" tabIndex={0} role="region" aria-label="Duration and arrival scaling">
        <table><thead><tr><th>Systems scenario</th><th>Steps</th><th>Opposing arrivals</th><th>Submissions</th><th>Steps/s</th><th>p99 μs</th></tr></thead>
          <tbody>{Object.entries(data.systems).map(([name, value]) => <tr key={name}>
            <td>{name}</td><td>{value.stepsPerRun}</td><td>{value.medianOpposingArrivals ?? "—"}</td>
            <td>{value.medianSubmissions}</td><td>{value.medianStepsPerSecond.toFixed(0)}</td>
            <td>{value.medianP99Nanos === undefined ? "—" : (value.medianP99Nanos / 1000).toFixed(2)}</td>
          </tr>)}</tbody>
        </table>
      </div>}
      {data?.estimatorDiagnostics && <>
        <h3>Validation prediction buckets</h3>
        <p>{data.estimatorDiagnostics.description}</p>
        <div className="table-wrap" tabIndex={0} role="region" aria-label="Prediction bucket confidence intervals">
          <table><thead><tr><th>Predicted cost, cents</th><th>Fills</th><th>Seeds</th><th>Mean selection, cents</th><th>95% seed-block interval</th></tr></thead>
            <tbody>{data.estimatorDiagnostics.buckets.map((row) => <tr key={row.bucket}>
              <td>{row.bucket}</td><td>{row.fillCount}</td><td>{row.seedCount}</td>
              <td>{row.meanSeedSelectionCents.toFixed(3)}</td>
              <td>{row.selectionInterval95Cents.map((value) => value.toFixed(3)).join(" to ")}</td>
            </tr>)}</tbody></table>
        </div>
      </>}
    </section>
  );
}

type PhaseThreeStats = {
  meanExogenousNetPnlCents?: number;
  meanPublicNetPnlCents?: number;
  meanPublicNetExecutionContributionCents?: number;
  meanExogenousNetExecutionContributionCents?: number;
  publicNetExecutionCentsPerFilledUnit?: number | null;
  exogenousNetExecutionCentsPerFilledUnit?: number | null;
  actualFilledQuantity?: number;
  normalScenarioFilledQuantity?: number;
  meanAbsoluteActiveInventory?: number;
  p95MaxDrawdown?: number;
  meanAbsoluteExogenousNetPnlCents?: number;
  absoluteExogenousNetPnl95PercentCI_Cents?: number[];
  publicNetExecutionContributionCentsPerFilledUnit?: number | null;
  exogenousNetExecutionContributionCentsPerFilledUnit?: number | null;
  worstDecileDownsideLossCents2?: number;
};
type PhaseThreeReport = {
  validation: {
    decision: string;
    selectedCandidate?: string | null;
    strategyStatistics: Record<string, PhaseThreeStats>;
    pairedStatistics: Record<string, {
      meanImprovementCents: number;
      paired95PercentileCIImprovementDoubledCents: number[];
      meanImprovementByRegimeCents: Record<string, number>;
      positiveRegimeAdvantageConcentration: number | null;
      regimeConcentrationOver70Percent: boolean;
    }>;
    eligibilityGates: Record<string, Record<string, boolean>>;
  };
  final: null | {
    decision: string;
    selectedStrategy: string;
    strategyStatistics: Record<string, PhaseThreeStats>;
    pairedStatistics: {
      meanPairedNetPnlImprovementCents: number;
      pairedNetPnlImprovement95PercentCI_Cents: number[];
      nonTrendingMeanImprovementCents: number;
      meanImprovementByMarketCents: Record<string, number>;
    };
    eligibilityGates: Record<string, boolean>;
    absoluteProfitabilityEstablished: boolean;
    broadGeneralizationClaimAllowed: boolean;
  };
};

const dollars = (cents?: number | null) => cents === undefined || cents === null ? "Unavailable" : `$${(cents / 100).toFixed(2)}`;
const centsPerUnit = (cents?: number | null) => cents === undefined || cents === null ? "Unavailable" : `${cents.toFixed(4)}¢ / unit`;
const researchNumber = (value?: number | null, digits = 0) => value === undefined || value === null ? "Unavailable" : value.toLocaleString("en-US", { maximumFractionDigits: digits });
const researchPercent = (value?: number | null) => value === undefined || value === null ? "Unavailable" : `${(value * 100).toFixed(2)}%`;
const quantityRatio = (value?: number | null, control?: number | null) =>
  value == null || control == null || !Number.isFinite(value) || !Number.isFinite(control) || control <= 0
    ? "Unavailable" : `${(value / control * 100).toFixed(1)}%`;

export function PhaseThreePanel() {
  const [data, setData] = useState<PhaseThreeReport | null>(null);
  const [state, setState] = useState<"loading" | "ready" | "missing" | "error">("loading");
  useEffect(() => {
    const controller = new AbortController();
    fetch("/research/phase3.json", { signal: controller.signal })
      .then(async (response) => {
        if (response.status === 404) { setState("missing"); return null; }
        if (!response.ok) throw new Error(`HTTP ${response.status}`);
        return response.json() as Promise<PhaseThreeReport>;
      })
      .then((value) => { if (value) { setData(value); setState("ready"); } })
      .catch((error: unknown) => { if (!controller.signal.aborted) setState("error"); });
    return () => controller.abort();
  }, []);
  if (state === "loading") return <section className="panel phase-two"><h2>Phase III experiment record</h2><p role="status">Loading saved validation and held-out results…</p></section>;
  if (state === "missing") return <section className="panel phase-two"><h2>Phase III experiment record</h2><p>No saved Phase III validation artifact is available in this deployment.</p></section>;
  if (state === "error" || !data) return <section className="panel phase-two"><h2>Phase III experiment record</h2><p role="alert">Saved experiment results could not be loaded. The live simulation remains available.</p></section>;
  const validation = data.validation;
  const candidate = validation.selectedCandidate ?? "No candidate qualified";
  const control = validation.strategyStatistics.control;
  const selectedKey = selectedKeyByCase(Object.keys(validation.strategyStatistics), validation.selectedCandidate);
  const selected = selectedKey ? validation.strategyStatistics[selectedKey] : undefined;
  const pair = selectedKey ? validation.pairedStatistics[selectedKey] : undefined;
  return <section className="panel phase-two">
    <h2>Phase III validation and held-out decision</h2>
    <p>Saved synthetic research evidence · separate from the current live simulation · 50 paired validation seeds and balanced model/regime cells.</p>
    <p><strong>Validation decision: {validation.decision}.</strong> Selected candidate: {candidate}. The historical Phase II decision remains RETAIN_CONTROL.</p>
    {selected && pair && <>
      <dl>
        <div><dt>Paired exogenous improvement</dt><dd>{dollars(pair.meanImprovementCents)}</dd></div>
        <div><dt>Paired 95% seed-block interval</dt><dd>{pair.paired95PercentileCIImprovementDoubledCents.map((value) => dollars(value / 2)).join(" to ")}</dd></div>
        <div><dt>Mean public-reference net P&amp;L</dt><dd>{dollars(selected.meanPublicNetPnlCents)}</dd></div>
        <div><dt>Mean exogenous-reference net P&amp;L</dt><dd>{dollars(selected.meanExogenousNetPnlCents)}</dd></div>
        <div><dt>Public net execution / filled unit</dt><dd>{centsPerUnit(selected.publicNetExecutionCentsPerFilledUnit)}</dd></div>
        <div><dt>Exogenous net execution / filled unit</dt><dd>{centsPerUnit(selected.exogenousNetExecutionCentsPerFilledUnit)}</dd></div>
        <div><dt>Normal-scenario filled quantity vs control</dt><dd>{quantityRatio(selected.normalScenarioFilledQuantity, control?.normalScenarioFilledQuantity)}</dd></div>
        <div><dt>Mean absolute active inventory</dt><dd>{researchNumber(selected.meanAbsoluteActiveInventory, 2)} units</dd></div>
        <div><dt>95th percentile drawdown</dt><dd>{researchPercent(selected.p95MaxDrawdown)}</dd></div>
      </dl>
      <p className="notice">Validation candidates improved portfolio P&amp;L relative to control, but the selected candidate's advantage is concentrated in TRENDING. This limits generalization; it does not establish absolute profitability.</p>
      <h3>Validation strategy comparison</h3>
      <div className="table-wrap" tabIndex={0} role="region" aria-label="Phase III validation strategy comparison">
        <table><thead><tr><th>Strategy</th><th>Public net P&amp;L</th><th>Exogenous net P&amp;L</th><th>Public execution / unit</th><th>Exogenous execution / unit</th><th>Total filled quantity</th><th>Total vs control</th><th>Normal-scenario filled quantity</th><th>Normal quantity vs control</th></tr></thead>
          <tbody>{Object.entries(validation.strategyStatistics).map(([name, row]) => <tr key={name} aria-selected={name.toUpperCase() === validation.selectedCandidate?.toUpperCase()} className={name.toUpperCase() === validation.selectedCandidate?.toUpperCase() ? "selected-candidate" : undefined}>
            <td>{name}{name.toUpperCase() === validation.selectedCandidate?.toUpperCase() ? " · selected" : ""}</td>
            <td>{dollars(row.meanPublicNetPnlCents)}</td><td>{dollars(row.meanExogenousNetPnlCents)}</td>
            <td>{centsPerUnit(row.publicNetExecutionCentsPerFilledUnit)}</td>
            <td>{centsPerUnit(row.exogenousNetExecutionCentsPerFilledUnit)}</td>
            <td>{researchNumber(row.actualFilledQuantity)}</td><td>{quantityRatio(row.actualFilledQuantity, control?.actualFilledQuantity)}</td>
            <td>{researchNumber(row.normalScenarioFilledQuantity)}</td>
            <td>{quantityRatio(row.normalScenarioFilledQuantity, control?.normalScenarioFilledQuantity)}</td>
          </tr>)}</tbody></table>
      </div>
      <h3>Frozen eligibility gates</h3>
      <div className="table-wrap" tabIndex={0} role="region" aria-label="Phase III validation eligibility gates">
        <table><thead><tr><th>Gate</th><th>Result</th></tr></thead><tbody>
          {Object.entries(validation.eligibilityGates[selectedKey ?? ""] ?? {}).map(([name, passed]) =>
            <tr key={name}><td>{name.replaceAll(/([A-Z])/g, " $1")}</td><td>{passed ? "PASS" : "FAIL"}</td></tr>)}
        </tbody></table>
      </div>
    </>}
    {data.final ? <>
      <h3>Held-out final evaluation: {data.final.decision}</h3>
      <p>Selected: {data.final.selectedStrategy}. Absolute profitability {data.final.absoluteProfitabilityEstablished ? "established under the frozen test" : "not established"}.</p>
      <dl>
        <div><dt>Final paired improvement</dt><dd>{dollars(data.final.pairedStatistics.meanPairedNetPnlImprovementCents)}</dd></div>
        <div><dt>Final paired 95% interval</dt><dd>{data.final.pairedStatistics.pairedNetPnlImprovement95PercentCI_Cents.map(dollars).join(" to ")}</dd></div>
        <div><dt>Non-trending paired result</dt><dd>{dollars(data.final.pairedStatistics.nonTrendingMeanImprovementCents)}</dd></div>
      </dl>
      <p>Selected candidate absolute exogenous mean: {dollars(data.final.strategyStatistics[data.final.selectedStrategy.toLowerCase()]?.meanAbsoluteExogenousNetPnlCents)}; seed-block 95% interval: {data.final.strategyStatistics[data.final.selectedStrategy.toLowerCase()]?.absoluteExogenousNetPnl95PercentCI_Cents?.map(dollars).join(" to ") ?? "Unavailable"}.</p>
      <div className="table-wrap" tabIndex={0} role="region" aria-label="Phase III final strategy statistics">
        <table><thead><tr><th>Strategy</th><th>Mean exogenous P&amp;L</th><th>Exogenous execution / unit</th><th>Total filled quantity</th><th>Normal-scenario filled quantity</th><th>Drawdown</th><th>Active inventory</th></tr></thead>
          <tbody>{Object.entries(data.final.strategyStatistics).map(([name, row]) => <tr key={name} aria-selected={name.toUpperCase() === data.final?.selectedStrategy.toUpperCase()} className={name.toUpperCase() === data.final?.selectedStrategy.toUpperCase() ? "selected-candidate" : undefined}>
            <td>{name}{name.toUpperCase() === data.final?.selectedStrategy.toUpperCase() ? " · selected" : ""}</td><td>{dollars(row.meanAbsoluteExogenousNetPnlCents)}</td>
            <td>{centsPerUnit(row.exogenousNetExecutionContributionCentsPerFilledUnit)}</td>
            <td>{researchNumber(row.actualFilledQuantity)}</td><td>{researchNumber(row.normalScenarioFilledQuantity)}</td><td>{researchPercent(row.p95MaxDrawdown)}</td>
            <td>{researchNumber(row.meanAbsoluteActiveInventory, 2)}</td>
          </tr>)}</tbody></table>
      </div>
    </> : <p>Held-out outcome is not yet present.</p>}
  </section>;
}
