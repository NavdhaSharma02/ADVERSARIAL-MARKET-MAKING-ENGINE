import type { PhaseTwoDiagnostics } from "../components/PhaseTwoPanels";
export const strategies = [
  "FIXED",
  "INVENTORY",
  "VOLATILITY",
  "AVELLANEDA",
  "ADAPTIVE",
  "ADAPTIVE_FIXED",
] as const;
export const regimes = [
  "STABLE",
  "TRENDING",
  "MEAN_REVERTING",
  "HIGH_VOLATILITY",
  "LOW_LIQUIDITY",
  "SHOCK",
  "TOXIC",
  "AGGRESSIVE",
  "MIXED",
] as const;
export const opponents = [
  "NOISE",
  "MOMENTUM",
  "CONTRARIAN",
  "INFORMED",
  "SWEEPER",
  "COMPETING_MARKET_MAKER",
  "REGIME_SWITCHER",
  "SPOOFER",
  "QUOTE_STUFFER",
] as const;
export interface Config {
  seed: number;
  steps: number;
  strategy: string;
  regime: string;
  latencySteps: number;
  feeBps: number;
  volatility: number;
  liquidity: number;
  defenseEnabled: boolean;
  opponentWeights?: Record<string, number>;
  opponentQuantityMultiplier?: number;
  riskAversion?: number;
  arrivalDecay?: number;
  baseSize?: number;
  fixedHalfSpread?: number;
  marketModel?: "REFRESH_V1" | "PERSISTENT_V2";
  cancellationProbability?: number;
  externalTtl?: number;
  repricingTicks?: number;
  arrivalsPerStep?: number;
  competitorPlacementLatency?: number;
  competitorCancellationLatency?: number;
  trendDirection?: -1 | 1;
  weightedTouch?: boolean;
  trendAdjustment?: boolean;
  inventorySkew?: boolean;
  volatilitySpread?: boolean;
  directionalDefense?: boolean;
  symmetricDefense?: boolean;
  toxicitySizing?: boolean;
  empiricalAdverseSelection?: boolean;
  preserveQueue?: boolean;
  maximumRetainedQuoteAge?: number;
  adaptiveV2?: Record<string, number>;
  adverseThresholds?: { halveTicks: number; oneUnitTicks: number };
}
export interface Level {
  price: number;
  quantity: number;
}
export interface Trade extends Level {
  id: number | string;
  time: number | string;
  side: string;
  ours: boolean;
}
export interface Order extends Level {
  id: number | string;
  side: string;
  status: string;
}
export interface AuditEvent {
  sequence: number;
  time: number | string;
  type: string;
  message: string;
}
export interface Snapshot {
  step: number;
  time: number | string;
  mid: number;
  bestBid: number;
  bestAsk: number;
  ourBid: number | null;
  ourAsk: number | null;
  cash: number;
  inventory: number;
  reservedCash: number;
  reservedInventory: number;
  equity: number;
  realizedPnl: number;
  unrealizedPnl: number;
  fees: number;
  drawdown: number;
  toxicity: number;
  imbalance: number;
  volatility: number;
  regime: string;
  riskStatus: string;
  fills: number;
  orders: number;
  rejections: number;
  bids: Level[];
  asks: Level[];
  trades: Trade[];
  activeOrders: Order[];
  events: AuditEvent[];
}
export interface State {
  status: "IDLE" | "RUNNING" | "PAUSED" | "COMPLETED" | "STOPPED" | "ERROR";
  config: Config | null;
  snapshot: Snapshot | null;
  history: Snapshot[];
  summary: Record<string, unknown> | null;
  error: string | null;
  runOptions?: Record<string, unknown>;
  diagnostics?: {
    phase2?: PhaseTwoDiagnostics;
    toxicityEvidence?: Record<string, number>;
    markouts?: {
      executionId: string;
      time: number;
      horizon: number;
      side: string;
      quantity: number;
      gross: number;
      net: number;
      selection: number;
    }[];
  };
}
export interface Comparison {
  strategy: string;
  summary: Record<string, unknown>;
}
export const defaultConfig: Config = {
  seed: 42,
  steps: 2000,
  strategy: "ADAPTIVE_V2",
  regime: "MIXED",
  latencySteps: 2,
  feeBps: 1,
  volatility: 2,
  liquidity: 30,
  defenseEnabled: true,
  opponentWeights: {},
  opponentQuantityMultiplier: 1,
  riskAversion: 0.05,
  arrivalDecay: 0.5,
  baseSize: 5,
  fixedHalfSpread: 3,
  adaptiveV2: {
    betaW: 1, betaU: 0, inventoryCoefficient: 0.24, volatilityCoefficient: 1.5,
    latencyCoefficient: 0.2, defenseCoefficient: 12, minHalfSpread: 4,
    maxHalfSpread: 100, baseQuantity: 3,
  },
  weightedTouch: true,
  trendAdjustment: false,
  inventorySkew: true,
  volatilitySpread: true,
  directionalDefense: true,
  symmetricDefense: false,
  toxicitySizing: true,
  empiricalAdverseSelection: false,
  preserveQueue: true,
  maximumRetainedQuoteAge: 10,
};

export function isPromotedPreset(c: Config): boolean {
  const expected = defaultConfig.adaptiveV2!;
  const actual = c.adaptiveV2 ?? expected;
  return c.strategy === "ADAPTIVE_V2" &&
    c.defenseEnabled === true &&
    (c.riskAversion ?? 0.05) === 0.05 && (c.arrivalDecay ?? 0.5) === 0.5 &&
    (c.baseSize ?? 5) === 5 && (c.fixedHalfSpread ?? 3) === 3 &&
    Object.entries(expected).every(([key, value]) => actual[key] === value) &&
    c.weightedTouch === true && c.trendAdjustment === false && c.inventorySkew === true &&
    c.volatilitySpread === true && c.directionalDefense === true && c.symmetricDefense === false &&
    c.toxicitySizing === true && c.empiricalAdverseSelection === false && c.preserveQueue === true &&
    (c.maximumRetainedQuoteAge ?? 10) === 10;
}

export const selectedKeyByCase = (keys: string[], selected?: string | null) =>
  selected == null ? undefined : keys.find((key) => key.toUpperCase() === selected.toUpperCase());

export function executionCentsPerFilledUnit(
  meanExecution2?: number | null,
  runs?: number | null,
  filledQuantity?: number | null,
): string {
  if (meanExecution2 == null || !Number.isFinite(meanExecution2) ||
      runs == null || !Number.isInteger(runs) || runs <= 0 ||
      filledQuantity == null || !Number.isFinite(filledQuantity) || filledQuantity <= 0)
    return "Unavailable";
  return (meanExecution2 * runs / (2 * filledQuantity)).toFixed(4);
}
export const money = (value: unknown) =>
  typeof value === "number" && Number.isFinite(value)
    ? (value / 100).toLocaleString("en-US", {
        minimumFractionDigits: 2,
        maximumFractionDigits: 2,
      })
    : "—";
export const number = (value: unknown, digits = 0) =>
  typeof value === "number" && Number.isFinite(value)
    ? value.toLocaleString("en-US", { maximumFractionDigits: digits })
    : "—";
export const title = (value: string) =>
  value
    .replace(/([a-z])([A-Z])/g, "$1 $2")
    .replaceAll("_", " ")
    .toLowerCase()
    .replace(/^./, (c) => c.toUpperCase());

export const percent = (value: unknown) =>
  typeof value === "number" && Number.isFinite(value)
    ? `${(value * 100).toFixed(2)}%`
    : "—";
export const netPnl = (
  s:
    | Pick<Snapshot, "realizedPnl" | "unrealizedPnl" | "fees">
    | null
    | undefined,
) => (s ? s.realizedPnl + s.unrealizedPnl - s.fees : undefined);
