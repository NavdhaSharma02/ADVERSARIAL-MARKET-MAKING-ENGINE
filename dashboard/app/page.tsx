"use client";
import { AttributionPanel, DirectionalPanel, ExperimentPanel, PhaseThreePanel, QuoteReferencePanel } from "../components/PhaseTwoPanels";
import { useEffect, useMemo, useState, type FormEvent, type ReactNode } from "react";
import {
  CartesianGrid,
  Line,
  LineChart,
  ResponsiveContainer,
  Tooltip,
  XAxis,
  YAxis,
  Bar,
  BarChart,
} from "recharts";
import {
  defaultConfig,
  percent,
  netPnl,
  money,
  number,
  opponents,
  regimes,
  strategies,
  title,
  isPromotedPreset,
  type Comparison,
  type Config,
  type Snapshot,
  type State,
} from "../lib/types";

const views = [
  "Trading Overview",
  "Market Terminal",
  "Strategy Laboratory",
  "Market Intelligence",
  "Risk & Exposure",
  "Performance Analytics",
  "Execution Audit & Replay",
] as const;
type View = (typeof views)[number];
const descriptions = [
  "Execution, inventory and adversarial pressure in one view.",
  "Order book depth, working quotes and recent executions.",
  "Configure a deterministic experiment. Compare historical and experimental strategies.",
  "Observe toxic flow, imbalance and changing market regimes.",
  "Capital, exposure and execution constraints.",
  "Recorded performance and engine-reported outcomes.",
  "Inspect recorded snapshots and the engine event trail.",
];
const cashKeys = new Set([
  "cash",
  "availableCash",
  "positionNotional",
  "outstandingNotional",
  "maxOutstandingNotional",
  "maxPositionNotional",
  "grossPnl",
  "buyAndHoldPnl",
  "excessPnlOverBuyAndHold",
  "reservedCash",
  "equity",
  "finalEquity",
  "initialEquity",
  "pnl",
  "totalPnl",
  "netPnl",
  "realizedPnl",
  "unrealizedPnl",
  "fees",
  "totalFees",
  "profit",
]);
function metric(key: string, value: unknown) {
  if (
    [
      "drawdown",
      "maxDrawdown",
      "precision",
      "recall",
      "nearLimitFraction",
      "fillRate",
    ].includes(key)
  )
    return percent(value);
  return cashKeys.has(key)
    ? money(value)
    : typeof value === "number"
      ? number(value, 4)
      : typeof value === "boolean"
        ? value
          ? "Enabled"
          : "Disabled"
        : typeof value === "string"
          ? value
          : "—";
}
function validConfig(c: Config) {
  return (
    [
      c.seed,
      c.steps,
      c.latencySteps,
      c.feeBps,
      c.volatility,
      c.liquidity,
      c.opponentQuantityMultiplier ?? 1,
      c.riskAversion ?? 0.05,
      c.arrivalDecay ?? 0.5,
      c.baseSize ?? 5,
      c.fixedHalfSpread ?? 3,
    ].every(Number.isFinite) &&
    Number.isSafeInteger(c.seed) &&
    Number.isInteger(c.steps) &&
    Number.isInteger(c.latencySteps) &&
    Number.isInteger(c.liquidity) &&
    c.seed >= 0 &&
    c.steps >= 10 &&
    c.steps <= 20000 &&
    c.latencySteps >= 0 &&
    c.latencySteps <= 100 &&
    Number.isInteger(c.feeBps) &&
    c.feeBps >= 0 &&
    c.feeBps <= 100 &&
    c.volatility >= 0 &&
    c.volatility <= 100 &&
    c.liquidity >= 1 &&
    c.liquidity <= 1000 &&
    (c.opponentQuantityMultiplier ?? 1) > 0 &&
    (c.riskAversion ?? 0.05) > 0 &&
    (c.arrivalDecay ?? 0.5) > 0 &&
    Number.isInteger(c.baseSize ?? 5) &&
    (c.baseSize ?? 5) >= 1 &&
    Number.isInteger(c.fixedHalfSpread ?? 3) &&
    (c.fixedHalfSpread ?? 3) >= 1
  );
}
async function request<T>(
  path: string,
  body?: unknown,
  csrf?: string,
): Promise<T> {
  const response = await fetch(`/api/${path}`, {
    method: body === undefined ? "GET" : "POST",
    headers:
      body === undefined ? undefined : { "Content-Type": "application/json", "X-CSRF-Token": csrf ?? "" },
    body: body === undefined ? undefined : JSON.stringify(body),
    cache: "no-store",
    signal: AbortSignal.timeout(50_000),
  });
  if (!response.ok)
    throw new Error(
      `${response.status} ${response.statusText} · ${(await response.text()).slice(0, 200)}`,
    );
  return response.json();
}
function Panel({
  heading,
  detail,
  children,
}: {
  heading: string;
  detail?: string;
  children: ReactNode;
}) {
  return (
    <section className="panel">
      <div className="panel-heading">
        <h2>{heading}</h2>
        <span>{detail}</span>
      </div>
      {children}
    </section>
  );
}
function Empty({
  children = "Run a simulation to begin collecting observations.",
}: {
  children?: ReactNode;
}) {
  return (
    <div className="empty">
      <span aria-hidden="true">∿</span>
      <p>{children}</p>
    </div>
  );
}
function Stat({
  label,
  value,
  note = "Simulation observation",
  tone = "",
}: {
  label: string;
  value: string;
  note?: string;
  tone?: string;
}) {
  return (
    <div className="stat">
      <span>{label}</span>
      <strong className={`numeric ${tone}`}>{value}</strong>
      <small>{note}</small>
    </div>
  );
}
const equityLines = [{ key: "equity", label: "Equity", color: "var(--chart-primary)" }];
const priceLines = [
  { key: "mid", label: "Mid price", color: "var(--text-primary)" },
  { key: "ourBid", label: "Our bid", color: "var(--positive)" },
  { key: "ourAsk", label: "Our ask", color: "var(--negative)" },
];
function Series({
  data,
  lines,
  currency = false,
  percentage = false,
}: {
  data: Snapshot[];
  lines: { key: string; label: string; color: string }[];
  currency?: boolean;
  percentage?: boolean;
}) {
  const chartData = useMemo(
    () =>
      data.map((row) => ({
        ...row,
        ourBid: row.ourBid || null,
        ourAsk: row.ourAsk || null,
      })),
    [data],
  );
  if (!data.length) return <Empty />;
  return (
    <>
      <div
        className="chart"
        role="img"
        aria-label={`${lines.map((s) => s.label).join(", ")} by simulation step`}
      >
        <ResponsiveContainer width="100%" height="100%">
          <LineChart
            data={chartData}
            margin={{ top: 15, right: 16, bottom: 4, left: 5 }}
            accessibilityLayer
          >
            <CartesianGrid
              stroke="var(--border-subtle)"
              vertical={false}
              strokeDasharray="3 5"
            />
            <XAxis
              dataKey="step"
              tickLine={false}
              axisLine={false}
              minTickGap={60}
              tick={{ fill: "var(--text-secondary)", fontSize: 11 }}
            />
            <YAxis
              width={75}
              domain={["auto", "auto"]}
              tickLine={false}
              axisLine={false}
              tick={{ fill: "var(--text-secondary)", fontSize: 11 }}
              tickFormatter={(v) =>
                percentage ? percent(v) : currency ? money(v) : number(v, 2)
              }
            />
            <Tooltip
              contentStyle={{
                background: "var(--surface-elevated)",
                border: "1px solid var(--border)",
                borderRadius: 4,
                fontSize: 12,
              }}
              labelFormatter={(v) => `Step ${v}`}
              formatter={(v, name) => [
                percentage ? percent(v) : currency ? money(v) : number(v, 4),
                name,
              ]}
            />
            {lines.map((s) => (
              <Line
                key={s.key}
                dataKey={s.key}
                name={s.label}
                stroke={s.color}
                strokeWidth={1.8}
                dot={false}
                isAnimationActive={false}
                connectNulls={false}
              />
            ))}
          </LineChart>
        </ResponsiveContainer>
      </div>
      <div className="chart-foot">
        {lines.map((l) => (
          <span key={l.key}>
            <i style={{ background: l.color }} />
            {l.label}
          </span>
        ))}
        <span className="observations">{data.length} observations</span>
      </div>
    </>
  );
}
function Metrics({
  summary,
}: {
  summary: Record<string, unknown> | null | undefined;
}) {
  const entries = Object.entries(summary || {}).filter(([, v]) =>
    ["number", "string", "boolean"].includes(typeof v),
  );
  return entries.length ? (
    <dl className="metric-list">
      {entries.map(([key, value]) => (
        <div key={key}>
          <dt>{title(key)}</dt>
          <dd className="numeric">{metric(key, value)}</dd>
        </div>
      ))}
    </dl>
  ) : (
    <Empty>No summary has been reported by the engine.</Empty>
  );
}
function Book({ snapshot: s }: { snapshot: Snapshot | null | undefined }) {
  const bids = s?.bids || [],
    asks = s?.asks || [],
    max = Math.max(
      1,
      ...bids.map((l) => l.quantity),
      ...asks.map((l) => l.quantity),
    );
  return (
    <Panel heading="Order book" detail="PRICE / UNITS">
      <div className="book-head">
        <span>Bid size</span>
        <span>Bid</span>
        <span>Ask</span>
        <span>Ask size</span>
      </div>
      {!bids.length && !asks.length ? (
        <Empty>Waiting for book depth.</Empty>
      ) : (
        Array.from({ length: Math.max(bids.length, asks.length) }, (_, i) => (
          <div className="book-row numeric" key={i}>
            <span
              className="depth buy"
              style={{
                backgroundSize: `${((bids[i]?.quantity || 0) / max) * 100}% 100%`,
              }}
            >
              {number(bids[i]?.quantity)}
            </span>
            <span className="green">{money(bids[i]?.price)}</span>
            <span className="red">{money(asks[i]?.price)}</span>
            <span
              className="depth sell"
              style={{
                backgroundSize: `${((asks[i]?.quantity || 0) / max) * 100}% 100%`,
              }}
            >
              {number(asks[i]?.quantity)}
            </span>
          </div>
        ))
      )}
      <div className="book-spread">
        Spread{" "}
        <strong className="numeric">
          {s ? money(s.bestAsk - s.bestBid) : "—"}
        </strong>
      </div>
    </Panel>
  );
}
function Events({
  snapshot: s,
  filter = "",
}: {
  snapshot: Snapshot | null | undefined;
  filter?: string;
}) {
  const events = (s?.events || []).filter((e) =>
    `${e.sequence} ${e.type} ${e.message}`
      .toLowerCase()
      .includes(filter.toLowerCase()),
  );
  return (
    <Panel heading="Event journal" detail={`${events.length} IN SNAPSHOT`}>
      <div
        className="table-wrap"
        tabIndex={0}
        role="region"
        aria-label="Scrollable data table"
      >
        <table>
          <thead>
            <tr>
              <th>Sequence</th>
              <th>Time (step)</th>
              <th>Type</th>
              <th>Message</th>
            </tr>
          </thead>
          <tbody>
            {events
              .slice()
              .reverse()
              .map((e, i) => (
                <tr key={`${e.sequence}-${i}`}>
                  <td className="numeric muted">{e.sequence}</td>
                  <td className="numeric muted">{e.time}</td>
                  <td>
                    <span className="tag">{e.type}</span>
                  </td>
                  <td>{e.message}</td>
                </tr>
              ))}
          </tbody>
        </table>
      </div>
      {!events.length && (
        <Empty>No matching engine events in this snapshot.</Empty>
      )}
    </Panel>
  );
}
export default function Terminal() {
  const [view, setView] = useState<View>("Trading Overview");
  const [state, setState] = useState<State | null>(null);
  const [config, setConfig] = useState<Config>(defaultConfig);
  const [connection, setConnection] = useState<
    "connecting" | "live" | "disconnected"
  >("disconnected");
  const [csrf, setCsrf] = useState<string | null>(null);
  const [local, setLocal] = useState(false);
  const [liveRequested, setLiveRequested] = useState(false);
  const [password, setPassword] = useState("");
  const [signingIn, setSigningIn] = useState(false);
  const [sessionError, setSessionError] = useState("");
  const [error, setError] = useState("");
  const [pending, setPending] = useState("");
  const [retry, setRetry] = useState(0);
  const [comparisons, setComparisons] = useState<Comparison[]>([]);
  const [compareMetric, setCompareMetric] = useState("");
  const [replayStep, setReplayStep] = useState<number | null>(null);
  const [eventFilter, setEventFilter] = useState("");
  const [health, setHealth] = useState("");
  const [benchmark, setBenchmark] = useState<{
    environment: Record<string, unknown>;
    rows: {
      group: string;
      config: { strategy: string };
      stepsPerSecond: number;
      latencyP99Ns: number;
      runtimeMs: number;
    }[];
  } | null>(null);
  const [benchmarkError, setBenchmarkError] = useState("");
  useEffect(() => {
    if (view !== "Performance Analytics") return;
    const controller = new AbortController();
    fetch("/research/benchmark.json", { signal: controller.signal })
      .then((response) => {
        if (!response.ok) throw new Error("Saved benchmark unavailable");
        return response.json();
      })
      .then(setBenchmark)
      .catch((e) => { if (!controller.signal.aborted) setBenchmarkError(String(e)); });
    return () => controller.abort();
  }, [view]);

  useEffect(() => {
    const controller = new AbortController();
    fetch("/api/session", { signal: controller.signal, cache: "no-store" })
      .then((response) => response.json())
      .then((session) => {
        if (controller.signal.aborted) return;
        setCsrf(session.csrf);
        setLocal(session.local);
        if (session.local) setLiveRequested(true);
      })
      .catch(() => {});
    return () => controller.abort();
  }, []);

  useEffect(() => {
    if (!csrf || !liveRequested) return;
    let stream: EventSource | undefined;
    let timer: ReturnType<typeof setTimeout> | undefined;
    let retries = 0;
    let lastStatus: string | undefined;
    let cancelled = false;

    function disconnect() {
      stream?.close();
      clearTimeout(timer);
      setConnection("disconnected");
    }

    function connect() {
      if (cancelled || document.hidden) return;
      let received = false;
      const source = new EventSource("/api/stream");
      stream = source;
      setConnection("connecting");
      source.addEventListener("state", (event) => {
        if (cancelled || source.readyState === EventSource.CLOSED) return;
        try {
          const value = JSON.parse((event as MessageEvent).data) as State;
          if (!value.status) throw new Error();
          received = true;
          lastStatus = value.status;
          setState(value);
          if (value.status === "IDLE") setReplayStep(null);
          setConnection("live");
        } catch {
          setError("The engine sent an unreadable state event.");
        }
      });
      source.onerror = () => {
        disconnect();
        if (cancelled || document.hidden) return;
        if (!local && received && lastStatus !== "RUNNING") {
          setLiveRequested(false);
        } else if (retries < 2) {
          timer = setTimeout(connect, [2000, 5000][retries++]);
        } else {
          setError("Live connection ended. Reconnect to try again. A restarted engine returns an empty run.");
          setLiveRequested(false);
        }
      };
    }

    function hide() {
      if (document.hidden && !local) {
        disconnect();
        setLiveRequested(false);
      }
    }

    connect();
    document.addEventListener("visibilitychange", hide);
    return () => {
      cancelled = true;
      stream?.close();
      clearTimeout(timer);
      document.removeEventListener("visibilitychange", hide);
    };
  }, [csrf, liveRequested, local, retry]);

  async function signIn(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    setSigningIn(true);
    setSessionError("");
    try {
      const session = await request<{ csrf: string }>("demo-login", { password });
      setCsrf(session.csrf);
      setPassword("");
    } catch (e) {
      setSessionError(e instanceof Error ? e.message : "Sign-in failed");
    } finally {
      setSigningIn(false);
    }
  }

  async function signOut() {
    try {
      const response = await fetch("/api/session", { method: "DELETE",
        headers: { "X-CSRF-Token": csrf ?? "" } });
      if (!response.ok) throw new Error("Sign-out failed");
      setCsrf(null);
      setLiveRequested(false);
      setConnection("disconnected");
      setState(null);
      setComparisons([]);
      setHealth("");
    } catch {
      setSessionError("Sign-out failed. Try again.");
    }
  }

  const history = useMemo(
    () => (state?.history || []).slice(-2000),
    [state?.history],
  );
  const s = state?.snapshot,
    selected =
      replayStep === null
        ? s
        : history[Math.min(replayStep, Math.max(0, history.length - 1))];
  const busy = !!pending,
    running = state?.status === "RUNNING",
    paused = state?.status === "PAUSED",
    connected = connection === "live";
  const numericKeys = useMemo(
    () => [
      ...new Set(
        comparisons.flatMap((r) =>
          Object.entries(r.summary || {})
            .filter(([, v]) => typeof v === "number" && Number.isFinite(v))
            .map(([k]) => k),
        ),
      ),
    ],
    [comparisons],
  );
  const selectedMetric = numericKeys.includes(compareMetric)
    ? compareMetric
    : numericKeys[0] || "";
  const withinHostedLimits = (steps: number) =>
    local || (config.steps <= steps && (config.arrivalsPerStep ?? 1) <= 2);

  async function action(label: string, path: string, body: unknown) {
    if (path === "run" && (!validConfig(config) || !withinHostedLimits(5000))) {
      setError(
        "Use a valid configuration. Hosted runs allow 5,000 steps and two opposing arrivals per step.",
      );
      return;
    }
    setPending(label);
    setError("");
    try {
      setState(await request<State>(path, body, csrf ?? undefined));
      if (path === "run" || (body as { action?: string }).action === "reset")
        setReplayStep(null);
      if ((body as { action?: string }).action === "reset") {
        setConfig(defaultConfig);
        setComparisons([]);
        setEventFilter("");
      }
      if ((body as { action?: string }).action === "replay")
        setReplayStep(null);
    } catch (e) {
      setError(
        `${label} failed: ${e instanceof Error ? e.message : "Unknown error"}`,
      );
    } finally {
      setPending("");
    }
  }
  async function compare() {
    if (!validConfig(config) || !withinHostedLimits(2000)) {
      setError(
        "Use a valid configuration. Hosted comparisons allow 2,000 steps and two opposing arrivals per step.",
      );
      return;
    }
    setPending("Compare");
    setError("");
    try {
      setComparisons(
        (await request<{ results: Comparison[] }>("compare", config, csrf ?? undefined)).results ||
          [],
      );
    } catch (e) {
      setError(
        `Comparison failed: ${e instanceof Error ? e.message : "Unknown error"}`,
      );
    } finally {
      setPending("");
    }
  }
  async function exportResult() {
    setPending("Export");
    setError("");
    try {
      const result = await request<unknown>("export");
      const url = URL.createObjectURL(
        new Blob([JSON.stringify(result, null, 2)], {
          type: "application/json",
        }),
      );
      const a = document.createElement("a");
      a.href = url;
      a.download = "adversarial-market-making-engine-simulation.json";
      a.click();
      URL.revokeObjectURL(url);
    } catch (e) {
      setError(
        `Export failed: ${e instanceof Error ? e.message : "Unknown error"}`,
      );
    } finally {
      setPending("");
    }
  }
  const pnl = netPnl(s);
  const activeFeatures = (state?.runOptions?.features ?? {}) as Record<string, unknown>;
  const featureState = (key: string) => activeFeatures[key] === true ? "on" : "off";
  return (
    <div className="terminal">
      <a className="skip-link" href="#main">
        Skip to content
      </a>
      <aside className="sidebar">
        <a className="brand" href="/" aria-label="Adversarial Market-Making Engine home">
          <span className="brand-symbol" aria-hidden="true"><img src="/amme-mark.svg" alt="" /></span>
          <span>
            Adversarial Market-Making Engine<small>Simulation terminal</small>
          </span>
        </a>
        <div className="workspace">
          Simulation environment
        </div>
        <nav aria-label="Main navigation">
          {views.map((item, i) => (
            <button
              key={item}
              className={view === item ? "nav-item active" : "nav-item"}
              onClick={() => setView(item)}
              aria-current={view === item ? "page" : undefined}
            >
              <span className="nav-icon" aria-hidden="true">
                {["◫", "≋", "⌘", "⌁", "◇", "▤", "↺"][i]}
              </span>
              {item}
              <span className="nav-index">0{i + 1}</span>
            </button>
          ))}
        </nav>
        <div className="sidebar-bottom">
          <div>
            <span className={`live-dot ${connected ? "green-dot" : "amber"}`} />
            {connected ? "Engine connected" : "Engine unavailable"}
          </div>
          <p>
            Deterministic market simulation.
            <br />
            No live capital or market orders.
          </p>
          <button
            className="text-button"
            disabled={!csrf}
            onClick={async () => {
              try {
                setHealth(JSON.stringify(await request<unknown>("health")));
              } catch (e) {
                setHealth(
                  e instanceof Error ? e.message : "Health check failed",
                );
              }
            }}
          >
            Check engine health
          </button>
          {health && (
            <p className="health" role="status">
              {health}
            </p>
          )}
        </div>
      </aside>
      <div className="main-shell">
        <header className="topbar">
          <div className="breadcrumb">
            Workspace <span>/</span> <strong>{view}</strong>
          </div>
          <div className="topbar-meta">
          <span className="simulation-badge">Simulation only</span>
            <span className="numeric">
              Seed {state?.config?.seed ?? config.seed}
            </span>
            <span className={connected ? "green" : "muted"} role="status">
              {title(connection)}
            </span>
          </div>
        </header>
        <main id="main">
          <div className="page-heading">
            <div>
              <h1>{view}</h1>
              <p>{descriptions[views.indexOf(view)]}</p>
            </div>
            <div className="run-state">
              <span className={`live-dot ${running ? "green-dot" : "amber"}`} />
              <strong>{state?.status ? title(state.status) : "Awaiting engine"}</strong>
              <span className="numeric">
                Step {number(s?.step)} / {number(state?.config?.steps)}
              </span>
            </div>
          </div>
          {(error || state?.error) && (
            <div className="alert" role="alert">
              {error || state?.error}
            </div>
          )}
          {!csrf && (
            <form className="connection-banner" onSubmit={signIn}>
              <label htmlFor="demo-password">Live demo password</label>
              <input id="demo-password" type="password" autoComplete="current-password"
                required maxLength={256} value={password} onChange={(e) => setPassword(e.target.value)} />
              <button disabled={signingIn}>Sign in</button>
            </form>
          )}
          {sessionError && <div className="alert" role="alert">{sessionError}</div>}
          {csrf && (
            <div className="connection-banner">
              <span role="status">
                {connection === "connecting" ? "Connecting. A sleeping engine may take a moment."
                  : connected ? "Live engine · shared demo"
                  : "Live feed closed. Last observations may be stale. Engine restarts clear runs."}
              </span>
              {!connected && connection !== "connecting" && <button onClick={() => {
                setError("");
                setLiveRequested(true);
                setRetry((n) => n + 1);
              }}>{state ? "Reconnect" : "Connect live engine"}</button>}
              {!local && connected && <button onClick={() => {
                setLiveRequested(false);
                setConnection("disconnected");
              }}>Disconnect</button>}
              {!local && <button onClick={signOut}>Sign out</button>}
            </div>
          )}
          <div className="control-bar">
            <div className="controls">
              <button
                className="primary"
                disabled={
                  busy ||
                  !connected ||
                  running ||
                  paused ||
                  !validConfig(config)
                }
                onClick={() => action("Run", "run", config)}
              >
                ▶ Run simulation
              </button>
              <button
                disabled={busy || !connected || (!running && !paused)}
                onClick={() =>
                  action(paused ? "Resume" : "Pause", "control", {
                    action: paused ? "resume" : "pause",
                  })
                }
              >
                {paused ? "▷ Resume" : "Ⅱ Pause"}
              </button>
              <button
                disabled={busy || !connected || (!running && !paused)}
                onClick={() => action("Stop", "control", { action: "stop" })}
              >
                □ Stop
              </button>
              <button
                disabled={busy || !connected || running}
                onClick={() => action("Reset", "control", { action: "reset" })}
              >
                ↺ Reset
              </button>
            </div>
            <button disabled={busy || !s} onClick={exportResult}>
              ↓ Export JSON
            </button>
            {pending && (
              <span className="pending" role="status">
                {pending}…
              </span>
            )}
          </div>
          {view === "Trading Overview" && (
            <>
              <AttributionPanel data={state?.diagnostics?.phase2} />
              <div className="stats-grid">
                <Stat
                  label="Portfolio equity"
                  value={money(s?.equity)}
                  note="Cash + marked inventory · currency"
                />
                <Stat
                  label="Total P&L"
                  value={money(pnl)}
                  note="Realized + unrealized − fees · currency"
                  tone={(pnl ?? 0) >= 0 ? "green" : "red"}
                />
                <Stat
                  label="Inventory"
                  value={number(s?.inventory)}
                  note="Units held"
                />
                <Stat
                  label="Market mid"
                  value={money(s?.mid)}
                  note={
                    s ? `${title(s.regime)} regime` : "Awaiting observations"
                  }
                />
              </div>
              <div className="grid-main">
                <Panel heading="Equity trajectory" detail="MARK TO MARKET">
                  <Series data={history} lines={equityLines} currency />
                </Panel>
                <Panel heading="Execution pulse" detail="CURRENT RUN">
                  <Metrics
                    summary={
                      s
                        ? {
                            fills: s.fills,
                            fillRate: state?.summary?.fillRate,
                            orders: s.orders,
                            rejections: s.rejections,
                            fees: s.fees,
                            riskStatus: s.riskStatus,
                            defenseEnabled: state?.config?.defenseEnabled,
                          }
                        : null
                    }
                  />
                  <div className="insight">
                    <span>EXPERIMENT CONTEXT</span>
                    <p>
                      {state?.config
                        ? `${title(state.config.strategy)} strategy in ${title(state.config.regime).toLowerCase()} conditions.`
                        : "Market making, under the microscope."}
                    </p>
                  </div>
                </Panel>
              </div>
              <div className="grid-two">
                <Panel heading="Quote positioning" detail="CURRENCY">
                  <Series data={history} lines={priceLines} currency />
                </Panel>
                <Book snapshot={s} />
              </div>
            </>
          )}
          {view === "Market Terminal" && (
            <>
              <QuoteReferencePanel data={state?.diagnostics?.phase2} />
              <div className="stats-grid">
                <Stat label="Best bid" value={money(s?.bestBid)} tone="green" />
                <Stat label="Best ask" value={money(s?.bestAsk)} tone="red" />
                <Stat label="Our bid" value={money(s?.ourBid || null)} />
                <Stat label="Our ask" value={money(s?.ourAsk || null)} />
              </div>
              <div className="grid-main">
                <Panel
                  heading="Market & working quotes"
                  detail="CURRENCY / STEP"
                >
                  <Series data={history} lines={priceLines} currency />
                </Panel>
                <Book snapshot={s} />
              </div>
              <div className="grid-two">
                <Panel heading="Recent trades" detail="LATEST SNAPSHOT">
                  <div
                    className="table-wrap"
                    tabIndex={0}
                    role="region"
                    aria-label="Scrollable data table"
                  >
                    <table>
                      <thead>
                        <tr>
                          <th>Time (step)</th>
                          <th>Aggressor</th>
                          <th>Price</th>
                          <th>Units</th>
                          <th>Source</th>
                        </tr>
                      </thead>
                      <tbody>
                        {(s?.trades || [])
                          .slice()
                          .reverse()
                          .map((t, i) => (
                            <tr key={`${t.id}-${i}`}>
                              <td className="numeric muted">{t.time}</td>
                              <td
                                className={
                                  t.side.toUpperCase() === "BUY"
                                    ? "green"
                                    : "red"
                                }
                              >
                                {t.side}
                              </td>
                              <td className="numeric">{money(t.price)}</td>
                              <td className="numeric">{number(t.quantity)}</td>
                              <td>
                                {t.ours ? (
                                  <span className="tag">OUR FILL</span>
                                ) : (
                                  "Market"
                                )}
                              </td>
                            </tr>
                          ))}
                      </tbody>
                    </table>
                  </div>
                  {!s?.trades?.length && <Empty>No trades received.</Empty>}
                </Panel>
                <Panel heading="Active orders" detail="ENGINE ORDERS">
                  <div
                    className="table-wrap"
                    tabIndex={0}
                    role="region"
                    aria-label="Scrollable data table"
                  >
                    <table>
                      <thead>
                        <tr>
                          <th>Order ID</th>
                          <th>Side</th>
                          <th>Price</th>
                          <th>Units</th>
                          <th>Status</th>
                        </tr>
                      </thead>
                      <tbody>
                        {(s?.activeOrders || []).map((o) => (
                          <tr key={o.id}>
                            <td className="numeric">{o.id}</td>
                            <td>{o.side}</td>
                            <td className="numeric">{money(o.price)}</td>
                            <td className="numeric">{number(o.quantity)}</td>
                            <td>
                              <span className="tag">{o.status}</span>
                            </td>
                          </tr>
                        ))}
                      </tbody>
                    </table>
                  </div>
                  {!s?.activeOrders?.length && (
                    <Empty>No working orders.</Empty>
                  )}
                </Panel>
              </div>
            </>
          )}
          {view === "Strategy Laboratory" && (
            <>
              <div className="grid-main">
                <Panel heading="Experiment configuration" detail="NEXT RUN">
                  <form
                    onSubmit={(e) => {
                      e.preventDefault();
                      action("Run", "run", config);
                    }}
                  >
                    <div className="form-grid">
                      <label>
                        Strategy
                        <select
                          value={config.strategy}
                          onChange={(e) =>
                            setConfig({ ...config, strategy: e.target.value })
                          }
                        >
                          {[...strategies, "ADAPTIVE_CONTROL", "ADAPTIVE_V2", "ADAPTIVE_FIXED", "ADAPTIVE_SIDE_AWARE"].map((v) => (
                            <option key={v} value={v}>
                              {v === "ADAPTIVE_V2" ? "ADAPTIVE V2 · Phase III promoted" :
                                v === "ADAPTIVE_CONTROL" ? "Adaptive control · historical comparator" :
                                v === "ADAPTIVE_FIXED" || v === "ADAPTIVE_SIDE_AWARE" ? `${title(v)} · experimental, not selected` : title(v)}
                            </option>
                          ))}
                        </select>
                        {config.strategy === "ADAPTIVE_V2" && <small role="status">
                          {isPromotedPreset(config) ? "PHASE3_PROMOTED_ADAPTIVE_V2 · frozen preset" : "Custom ADAPTIVE_V2 configuration · not the frozen preset"}
                        </small>}
                      </label>
                      <label>Liquidity model
                        <select value={config.marketModel ?? "REFRESH_V1"} onChange={(e) =>
                          setConfig({...config, marketModel: e.target.value as Config["marketModel"]})}>
                          <option value="REFRESH_V1">Refresh V1</option>
                          <option value="PERSISTENT_V2">Persistent V2</option>
                        </select>
                      </label>
                      <label>Trend direction
                        <select value={config.trendDirection ?? ""} onChange={(e) =>
                          setConfig({...config, trendDirection: e.target.value === "" ? undefined : Number(e.target.value) as -1 | 1})}>
                          <option value="">Model default</option>
                          <option value="1">Positive</option>
                          <option value="-1">Negative</option>
                        </select>
                      </label>
                      {([
                        ["cancellationProbability", "External cancellation probability", 0.1, 0, 1, 0.01],
                        ["externalTtl", "External order lifetime", 30, 1, 100000, 1],
                        ["repricingTicks", "External repricing threshold", 8, 1, 100000, 1],
                        ["arrivalsPerStep", "Opposing arrivals per step", 1, 1, 10, 1],
                      ] as const).map(([key, label, fallback, min, max, step]) => <label key={key}>{label}
                        <input type="number" min={min} max={max} step={step} value={config[key] ?? fallback}
                          onChange={(event) => setConfig({...config, [key]: Number(event.target.value)})} />
                      </label>)}
                      {([ ["competitorPlacementLatency", "Competitor placement latency"],
                        ["competitorCancellationLatency", "Competitor cancellation latency"] ] as const).map(([key, label]) =>
                        <label key={key}>{label}
                          <input type="number" min={0} max={100} step={1} value={config[key] ?? ""}
                            placeholder="Model default" onChange={(event) => setConfig({...config,
                              [key]: event.target.value === "" ? undefined : Number(event.target.value)})} />
                        </label>)}
                      {config.strategy === "ADAPTIVE_V2" && ([
                        ["betaW", "Weighted-touch coefficient", 1], ["betaU", "Trend coefficient", 0],
                        ["inventoryCoefficient", "Inventory coefficient", 0.24], ["volatilityCoefficient", "Volatility coefficient", 1.5],
                        ["latencyCoefficient", "Latency coefficient", 0.2], ["defenseCoefficient", "Defense coefficient", 12],
                        ["minHalfSpread", "Minimum half-spread", 4], ["maxHalfSpread", "Maximum half-spread", 100],
                        ["baseQuantity", "Candidate base quantity", 3],
                      ] as const).map(([key, label, defaultValue]) => <label key={key}>{label}
                        <input type="number" min={0} step="any" value={config.adaptiveV2?.[key] ?? defaultValue}
                          onChange={(e) => setConfig({...config, adaptiveV2: {
                            betaW: 1, betaU: 0, inventoryCoefficient: 0.24, volatilityCoefficient: 1.5,
                            latencyCoefficient: 0.2, defenseCoefficient: 12, minHalfSpread: 4,
                            maxHalfSpread: 100, baseQuantity: 3, ...config.adaptiveV2, [key]: Number(e.target.value)
                          }})} />
                      </label>)}
                      {config.strategy === "ADAPTIVE_SIDE_AWARE" && ([
                        ["halveTicks", "Halve size above adverse ticks", 2], ["oneUnitTicks", "One unit above adverse ticks", 4],
                      ] as const).map(([key, label, defaultValue]) => <label key={key}>{label}
                        <input type="number" min={0.01} step="any" value={config.adverseThresholds?.[key] ?? defaultValue}
                          onChange={(e) => setConfig({...config, adverseThresholds: {
                            halveTicks: 2, oneUnitTicks: 4, ...config.adverseThresholds, [key]: Number(e.target.value)
                          }})} />
                      </label>)}
                      <label>Maximum retained quote age
                        <input type="number" min={1} value={config.maximumRetainedQuoteAge ?? (config.strategy === "ADAPTIVE_V2" ? 10 : 15)}
                          onChange={(e) => setConfig({...config, maximumRetainedQuoteAge: Number(e.target.value)})} />
                      </label>
                      {([
                        ["weightedTouch", "Weighted touch"], ["trendAdjustment", "Trend adjustment"],
                        ["inventorySkew", "Inventory skew"], ["volatilitySpread", "Volatility spread"],
                        ["directionalDefense", "Directional spread defense"], ["symmetricDefense", "Symmetric spread defense"], ["toxicitySizing", "Adverse sizing"],
                        ["empiricalAdverseSelection", "Empirical adverse selection"], ["preserveQueue", "Queue preservation"],
                      ] as const).map(([key, label]) => <label key={key}>{label}
                        <select value={config[key] === undefined ? "" : String(config[key])}
                          onChange={(e) => setConfig({...config, [key]: e.target.value === "" ? undefined : e.target.value === "true"})}>
                          <option value="">Strategy default</option><option value="true">Enabled</option><option value="false">Disabled</option>
                        </select>
                      </label>)}
                      {config.strategy === "ADAPTIVE_V2" && config.symmetricDefense &&
                        <p>Symmetric defense applies the flow-magnitude risk to both sides.</p>}
                      <label>
                        Market regime
                        <select
                          value={config.regime}
                          onChange={(e) =>
                            setConfig({ ...config, regime: e.target.value })
                          }
                        >
                          {regimes.map((v) => (
                            <option key={v} value={v}>
                              {title(v)}
                            </option>
                          ))}
                        </select>
                      </label>
                      <label>
                        Opposing flow
                        <select
                          value={
                            Object.keys(config.opponentWeights || {})[0] || ""
                          }
                          onChange={(e) =>
                            setConfig({
                              ...config,
                              opponentWeights: e.target.value
                                ? { [e.target.value]: 1 }
                                : {},
                            })
                          }
                        >
                          <option value="">Regime schedule</option>
                          {opponents.map((v) => (
                            <option key={v} value={v}>
                              {title(v)}
                            </option>
                          ))}
                        </select>
                      </label>
                      {(
                        [
                          {
                            key: "seed",
                            label: "Random seed",
                            min: 0,
                            step: 1,
                          },
                          {
                            key: "steps",
                            label: "Duration (steps)",
                            min: 10,
                            step: 1,
                          },
                          {
                            key: "latencySteps",
                            label: "Latency (steps)",
                            min: 0,
                            step: 1,
                          },
                          {
                            key: "feeBps",
                            label: "Fee (basis points)",
                            min: 0,
                            step: 1,
                          },
                          {
                            key: "volatility",
                            label: "Volatility",
                            min: 0,
                            step: 0.1,
                          },
                          {
                            key: "liquidity",
                            label: "Liquidity (units)",
                            min: 1,
                            step: 1,
                          },
                          {
                            key: "opponentQuantityMultiplier",
                            label: "Opposing quantity multiplier",
                            min: 0.1,
                            step: 0.1,
                          },
                          {
                            key: "riskAversion",
                            label: "Risk aversion",
                            min: 0.001,
                            step: 0.001,
                          },
                          {
                            key: "arrivalDecay",
                            label: "Arrival decay",
                            min: 0.001,
                            step: 0.001,
                          },
                          {
                            key: "baseSize",
                            label: "Base order size (units)",
                            min: 1,
                            step: 1,
                          },
                          {
                            key: "fixedHalfSpread",
                            label: "Fixed half spread (cents)",
                            min: 1,
                            step: 1,
                          },
                        ] as const
                      ).map((f) => (
                        <label key={f.key}>
                          {f.label}
                          <input
                            type="number"
                            required
                            min={f.min}
                            step={f.step}
                            value={
                              Number.isFinite(config[f.key])
                                ? config[f.key]
                                : ""
                            }
                            onChange={(e) =>
                              setConfig({
                                ...config,
                                [f.key]: e.target.valueAsNumber,
                              })
                            }
                          />
                        </label>
                      ))}
                    </div>
                    <label className="checkbox">
                      <input
                        type="checkbox"
                        checked={config.defenseEnabled}
                        onChange={(e) =>
                          setConfig({
                            ...config,
                            defenseEnabled: e.target.checked,
                          })
                        }
                      />
                      <span>
                        Toxicity-defense master switch
                        <small>
                          This sets the toxicity-defense flag. Directional spread and adverse-size controls above are independent; the risk gate remains active either way.
                        </small>
                      </span>
                    </label>
                    {!validConfig(config) && (
                      <p role="alert">
                        Use 10 to 20,000 steps, integer fees 0 to 100 bps, latency
                        0 to 100, and valid positive strategy parameters.
                      </p>
                    )}
                    <div className="form-footer">
                      <button
                        className="primary"
                        type="submit"
                        disabled={
                          busy ||
                          !connected ||
                          running ||
                          paused ||
                          !validConfig(config)
                        }
                      >
                        Run experiment
                      </button>
                      <button
                        type="button"
                        disabled={busy || !connected || !validConfig(config)}
                        onClick={compare}
                      >
                        Compare all five strategies
                      </button>
                    </div>
                  </form>
                </Panel>
                <Panel heading="Research protocol" detail="DETERMINISTIC">
                  <div className="protocol">
                    <span className="big-number">05</span>
                    <h3>Strategies, shared conditions.</h3>
                    <p>
                      Compare evaluates every strategy using this configuration.
                      Results below are returned by the engine.
                    </p>
                    <p>
                      Edits apply to the next run. The active run retains its
                      submitted parameters.
                    </p>
                    {state?.config && (
                      <>
                        <h3>Active configuration</h3>
                        {state.runOptions && <>
                          <p>Last engine-reported preset: {String(state.runOptions.strategyPreset ?? "Unavailable")}</p>
                          {state.config.strategy === "ADAPTIVE_V2" && (() => {
                            const candidate = state.runOptions?.candidateA as Record<string, unknown> | undefined;
                            const features = state.runOptions?.features as Record<string, unknown> | undefined;
                            return <dl>
                              <div><dt>Effective weighted-touch coefficient</dt><dd>{number(candidate?.betaW, 3)}</dd></div>
                              <div><dt>Effective inventory coefficient</dt><dd>{number(candidate?.inventoryCoefficient, 3)}</dd></div>
                              <div><dt>Effective volatility coefficient</dt><dd>{number(candidate?.volatilityCoefficient, 3)}</dd></div>
                              <div><dt>Effective directional defense</dt><dd>{number(candidate?.defenseCoefficient, 3)}</dd></div>
                              <div><dt>Effective minimum half-spread</dt><dd>{number(candidate?.minHalfSpread, 3)} cents</dd></div>
                              <div><dt>Effective base quantity</dt><dd>{number(candidate?.baseQuantity)}</dd></div>
                              <div><dt>Queue preservation</dt><dd>{String(features?.preserveQueue ?? "Unavailable")}</dd></div>
                              <div><dt>Maximum retained quote age</dt><dd>{number(features?.maximumRetainedQuoteAge)} steps</dd></div>
                            </dl>;
                          })()}
                        </>}
                        <Metrics
                          summary={
                            state.config as unknown as Record<string, unknown>
                          }
                        />
                      </>
                    )}
                  </div>
                </Panel>
              </div>
              <Panel
                heading="Strategy comparison"
                detail="ACTUAL ENGINE SUMMARIES"
              >
                {comparisons.length ? (
                  <>
                    <label className="metric-picker">
                      Compare metric
                      <select
                        value={selectedMetric}
                        onChange={(e) => setCompareMetric(e.target.value)}
                      >
                        {numericKeys.map((k) => (
                          <option key={k} value={k}>
                            {title(k)}
                          </option>
                        ))}
                      </select>
                    </label>
                    {selectedMetric && (
                      <div
                        className="chart"
                        role="img"
                        aria-label={`${title(selectedMetric)} by strategy`}
                      >
                        <ResponsiveContainer width="100%" height="100%">
                          <BarChart
                            data={comparisons.map((r) => ({
                              strategy: r.strategy,
                              value:
                                typeof r.summary?.[selectedMetric] === "number"
                                  ? r.summary[selectedMetric]
                                  : null,
                            }))}
                            accessibilityLayer
                          >
                            <CartesianGrid stroke="var(--border-subtle)" vertical={false} />
                            <XAxis
                              dataKey="strategy"
                              tick={{ fill: "var(--text-secondary)", fontSize: 11 }}
                            />
                            <YAxis
                              tick={{ fill: "var(--text-secondary)", fontSize: 11 }}
                              tickFormatter={(v) => metric(selectedMetric, v)}
                              width={85}
                            />
                            <Tooltip
                              contentStyle={{
                                background: "var(--surface-elevated)",
                                border: "1px solid var(--border)",
                              }}
                              formatter={(v) => [
                                metric(selectedMetric, v),
                                title(selectedMetric),
                              ]}
                            />
                            <Bar
                              dataKey="value"
                              fill="var(--warning)"
                              radius={[3, 3, 0, 0]}
                              isAnimationActive={false}
                            />
                          </BarChart>
                        </ResponsiveContainer>
                      </div>
                    )}
                    <div className="comparison-cards">
                      {comparisons.map((r) => (
                        <div key={r.strategy}>
                          <h3>{title(r.strategy)}</h3>
                          <Metrics summary={r.summary} />
                        </div>
                      ))}
                    </div>
                  </>
                ) : (
                  <Empty>
                    Compare all five strategies under the same configuration.
                    This can take a few seconds.
                  </Empty>
                )}
              </Panel>
            </>
          )}
          {view === "Market Intelligence" && (
            <>
              <DirectionalPanel data={state?.diagnostics?.phase2} summary={state?.summary} />
              <div className="stats-grid">
                <Stat
                  label="Flow toxicity"
                  value={s ? `${number(s.toxicity * 100, 1)}%` : "—"}
                  note="Engine estimate, 0 to 100 percent"
                  tone="amber-text"
                />
                <Stat label="Book imbalance" value={number(s?.imbalance, 4)} />
                <Stat label="Volatility" value={number(s?.volatility, 4)} />
                <Stat label="Market regime" value={s ? title(s.regime) : "—"} />
              </div>
              <div className="grid-two">
                <Panel heading="Adversarial pressure" detail="TOXICITY">
                  <Series
                    data={history}
                    lines={[
                      { key: "toxicity", label: "Toxicity", color: "var(--chart-primary)" },
                    ]}
                  />
                </Panel>
                <Panel
                  heading="Displayed depth imbalance"
                  detail="ENGINE OBSERVATION"
                >
                  <Series
                    data={history}
                    lines={[
                      {
                        key: "imbalance",
                        label: "Imbalance",
                        color: "var(--chart-secondary)",
                      },
                    ]}
                  />
                </Panel>
              </div>
              <div className="grid-two">
                <Panel
                  heading="Detection evidence"
                  detail="PUBLIC OBSERVATIONS"
                >
                  <Metrics summary={state?.diagnostics?.toxicityEvidence} />
                  <p className="insight">
                    Heuristic score, not a probability of manipulation. Offline
                    precision/recall uses informed-agent labels only.
                  </p>
                </Panel>
                <Panel
                  heading="Matured fill markouts"
                  detail="10 VIRTUAL STEPS · CENTS / UNIT"
                >
                  {state?.diagnostics?.markouts?.length ? (
                    <div
                      className="table-wrap"
                      tabIndex={0}
                      role="region"
                      aria-label="Scrollable data table"
                    >
                      <table>
                        <thead>
                          <tr>
                            <th>Fill</th>
                            <th>Side</th>
                            <th>Net markout</th>
                            <th>Selection</th>
                          </tr>
                        </thead>
                        <tbody>
                          {state.diagnostics.markouts
                            .slice(-12)
                            .reverse()
                            .map((m) => (
                              <tr key={m.executionId}>
                                <td>{m.executionId}</td>
                                <td>{m.side}</td>
                                <td>{number(m.net, 2)}</td>
                                <td>{number(m.selection, 2)}</td>
                              </tr>
                            ))}
                        </tbody>
                      </table>
                    </div>
                  ) : (
                    <Empty>
                      No matured owned fills. Markouts require ten later steps;
                      terminal observations are censored.
                    </Empty>
                  )}
                </Panel>
              </div>
              <Events snapshot={s} />
            </>
          )}
          {view === "Risk & Exposure" && (
            <>
              <Panel
                heading="Independent risk limits"
                detail="LONG ONLY · NO BORROWING"
              >
                <Metrics
                  summary={{
                    maxInventory: 200,
                    maxOrderQuantity: 20,
                    maxOutstandingOrders: 8,
                    maxOutstandingNotional: 500000,
                    maxPositionNotional: 2500000,
                    maxDrawdown: 0.15,
                    maxMarketAgeSteps: 50,
                  }}
                />
              </Panel>
              <div className="stats-grid">
                <Stat
                  label="Risk status"
                  value={s?.riskStatus || "—"}
                  tone="amber-text"
                />
                <Stat
                  label="Drawdown"
                  value={percent(s?.drawdown)}
                  note="Peak-to-current equity decline"
                  tone="red"
                />
                <Stat
                  label="Reserved cash"
                  value={money(s?.reservedCash)}
                  note="Currency committed to orders"
                />
                <Stat
                  label="Reserved inventory"
                  value={number(s?.reservedInventory)}
                  note="Units committed to orders"
                />
              </div>
              <div className="grid-two">
                <Panel heading="Inventory exposure" detail="UNITS">
                  <Series
                    data={history}
                    lines={[
                      {
                        key: "inventory",
                        label: "Inventory",
                        color: "var(--chart-secondary)",
                      },
                    ]}
                  />
                </Panel>
                <Panel heading="Capital allocation" detail="CURRENCY">
                  <Metrics
                    summary={
                      s
                        ? {
                            cash: s.cash,
                            availableCash: s.cash - s.reservedCash,
                            positionNotional: s.inventory * s.mid,
                            outstandingNotional: s.activeOrders.reduce(
                              (n, o) => n + o.price * o.quantity,
                              0,
                            ),
                            reservedCash: s.reservedCash,
                            equity: s.equity,
                            realizedPnl: s.realizedPnl,
                            unrealizedPnl: s.unrealizedPnl,
                            rejections: s.rejections,
                          }
                        : null
                    }
                  />
                  <div className="insight">
                    <span>DEFENSE POLICY</span>
                    <p>
                      {state?.config
                        ? `Toxicity spread defense ${state.config.defenseEnabled ? "on" : "off"}; directional spread ${featureState("directionalDefense")}; adverse sizing ${featureState("toxicitySizing")}. The independent risk gate is always active.`
                        : "Start a run to inspect the active defense policy."}
                    </p>
                  </div>
                </Panel>
              </div>
              <Panel heading="Drawdown history" detail="PERCENT OF PEAK">
                <Series
                  data={history}
                  lines={[
                    { key: "drawdown", label: "Drawdown", color: "var(--negative)" },
                  ]}
                  percentage
                />
              </Panel>
            </>
          )}
          {view === "Performance Analytics" && (
            <>
              <><AttributionPanel data={state?.diagnostics?.phase2} /><ExperimentPanel /><PhaseThreePanel /></>
              <Panel
                heading="Measured system benchmarks"
                detail="SAVED ARTIFACT · NOT LIVE LATENCY"
              >
                {benchmark ? (
                  <>
                    <p className="insight">
                      Reference measurements from the recorded host below. Each
                      strategy: 45 synthetic runs, 2,000 steps; p99 is averaged
                      across runs, not a pooled percentile.
                    </p>
                    <div
                      className="table-wrap"
                      tabIndex={0}
                      role="region"
                      aria-label="Scrollable data table"
                    >
                      <table>
                        <thead>
                          <tr>
                            <th>Strategy</th>
                            <th>Mean steps / s</th>
                            <th>Mean run p99 (μs)</th>
                            <th>Mean runtime (ms)</th>
                          </tr>
                        </thead>
                        <tbody>
                          {strategies.map((name) => {
                            const rows = benchmark.rows.filter(
                              (r) =>
                                r.group === "out-of-sample" &&
                                r.config.strategy === name,
                            );
                            const mean = (
                              key:
                                | "stepsPerSecond"
                                | "latencyP99Ns"
                                | "runtimeMs",
                            ) =>
                              rows.length
                                ? rows.reduce((a, r) => a + r[key], 0) /
                                  rows.length
                                : undefined;
                            return (
                              <tr key={name}>
                                <td>{title(name)}</td>
                                <td>{number(mean("stepsPerSecond"), 0)}</td>
                                <td>
                                  {number(
                                    (mean("latencyP99Ns") ?? NaN) / 1000,
                                    2,
                                  )}
                                </td>
                                <td>{number(mean("runtimeMs"), 2)}</td>
                              </tr>
                            );
                          })}
                        </tbody>
                      </table>
                    </div>
                    <Metrics summary={benchmark.environment} />
                    <a href="/research/benchmark.json" download="benchmark.json">
                      Export recorded benchmark JSON
                    </a>
                  </>
                ) : (
                  <Empty>
                    {benchmarkError || "Loading saved benchmark artifact…"}
                  </Empty>
                )}
              </Panel>
              <div className="grid-main">
                <Panel heading="Portfolio performance" detail="CURRENCY">
                  <Series data={history} lines={equityLines} currency />
                </Panel>
                <Panel
                  heading="Engine summary"
                  detail={state?.status || "NO RUN"}
                >
                  <Metrics summary={state?.summary} />
                </Panel>
              </div>
              <div className="grid-two">
                <Panel heading="P&L decomposition" detail="CURRENCY">
                  <Series
                    data={history}
                    lines={[
                      {
                        key: "realizedPnl",
                        label: "Realized P&L",
                        color: "var(--positive)",
                      },
                      {
                        key: "unrealizedPnl",
                        label: "Unrealized P&L",
                        color: "var(--chart-secondary)",
                      },
                      { key: "fees", label: "Fees", color: "var(--chart-primary)" },
                    ]}
                    currency
                  />
                </Panel>
                <Panel heading="Execution counts" detail="CUMULATIVE">
                  <Series
                    data={history}
                    lines={[
                      { key: "fills", label: "Fills", color: "var(--positive)" },
                      { key: "orders", label: "Orders", color: "var(--chart-secondary)" },
                      {
                        key: "rejections",
                        label: "Rejections",
                        color: "var(--negative)",
                      },
                    ]}
                  />
                </Panel>
              </div>
            </>
          )}
          {view === "Execution Audit & Replay" && (
            <>
              <QuoteReferencePanel data={state?.diagnostics?.phase2} />
              <Panel heading="Replay timeline" detail="RECORDED SNAPSHOTS">
                <div className="replay-controls">
                  <label htmlFor="replay-step">
                    Snapshot{" "}
                    <strong className="numeric">
                      {selected ? `step ${selected.step}` : "—"}
                    </strong>
                  </label>
                  <input
                    id="replay-step"
                    type="range"
                    min="0"
                    max={Math.max(0, history.length - 1)}
                    value={
                      replayStep === null
                        ? Math.max(0, history.length - 1)
                        : Math.min(replayStep, Math.max(0, history.length - 1))
                    }
                    disabled={!history.length}
                    onChange={(e) => setReplayStep(Number(e.target.value))}
                  />
                  <button
                    disabled={!history.length}
                    onClick={() => setReplayStep(null)}
                  >
                    Latest
                  </button>
                  <button
                    disabled={
                      busy || !connected || running || paused || !history.length
                    }
                    onClick={() =>
                      action("Replay", "control", { action: "replay" })
                    }
                  >
                    ↺ Replay in engine
                  </button>
                </div>
                <p className="helper">
                  Scrubbing inspects retained observations locally (up to
                  2,000). Engine replay uses the recorded run configuration.
                </p>
              </Panel>
              <div className="stats-grid">
                <Stat label="Recorded step" value={number(selected?.step)} />
                <Stat label="Mid price" value={money(selected?.mid)} />
                <Stat label="Equity" value={money(selected?.equity)} />
                <Stat label="Inventory" value={number(selected?.inventory)} />
              </div>
              <div className="filter-row">
                <label>
                  Filter event journal
                  <input
                    type="search"
                    placeholder="Type, message or sequence…"
                    value={eventFilter}
                    onChange={(e) => setEventFilter(e.target.value)}
                  />
                </label>
                <span className="muted">
                  Snapshot time{" "}
                  <span className="numeric">{selected?.time ?? "—"}</span>
                </span>
              </div>
              <Events snapshot={selected} filter={eventFilter} />
              <div className="grid-two">
                <Book snapshot={selected} />
                <Panel heading="Snapshot inspection" detail="REPORTED VALUES">
                  <Metrics
                    summary={
                      selected
                        ? {
                            riskStatus: selected.riskStatus,
                            regime: selected.regime,
                            fills: selected.fills,
                            orders: selected.orders,
                            rejections: selected.rejections,
                            toxicity: selected.toxicity,
                            imbalance: selected.imbalance,
                          }
                        : null
                    }
                  />
                </Panel>
              </div>
            </>
          )}
          <footer>
            <span>
              Adversarial Market-Making Engine
            </span>
            <span>Simulation only · Independent candidate project for Yubi Problem 3</span>
          </footer>
        </main>
      </div>
    </div>
  );
}
