import test from "node:test";
import assert from "node:assert/strict";
import { money, percent, netPnl, defaultConfig, isPromotedPreset, selectedKeyByCase, executionCentsPerFilledUnit } from "../lib/types.ts";
test("net P&L subtracts actual fees", () =>
  assert.equal(netPnl({ realizedPnl: 50, unrealizedPnl: 25, fees: 10 }), 65));
test("drawdown ratios render as percentages, money as cents", () => {
  assert.equal(percent(0.0125), "1.25%");
  assert.equal(money(125), "1.25");
});
test("missing or undefined metrics stay absent", () => {
  assert.equal(percent(null), "—");
  assert.equal(money(NaN), "—");
  assert.equal(netPnl(null), undefined);
});
test("default and reset configuration identify the frozen promoted preset", () => {
  assert.equal(isPromotedPreset(defaultConfig), true);
  assert.equal(defaultConfig.maximumRetainedQuoteAge, 10);
  assert.equal(defaultConfig.adaptiveV2.baseQuantity, 3);
  assert.equal(isPromotedPreset({ ...defaultConfig, adaptiveV2: { ...defaultConfig.adaptiveV2, betaW: 0.5 } }), false);
  assert.equal(isPromotedPreset({ ...defaultConfig, defenseEnabled: false }), false);
  for (const key of ["weightedTouch", "trendAdjustment", "inventorySkew", "volatilitySpread", "directionalDefense", "symmetricDefense", "toxicitySizing", "empiricalAdverseSelection", "preserveQueue"]) {
    assert.equal(isPromotedPreset({ ...defaultConfig, [key]: !defaultConfig[key] }), false, `${key} changes the frozen preset`);
  }
});
test("candidate highlighting normalizes API strategy casing", () =>
  assert.equal(selectedKeyByCase(["control", "adaptive_v2"], "ADAPTIVE_V2"), "adaptive_v2"));
test("Phase II doubled-cent execution conversion is cents per filled unit", () => {
  assert.equal(executionCentsPerFilledUnit(800, 10, 1000), "4.0000");
  assert.equal(executionCentsPerFilledUnit(-800, 10, 1000), "-4.0000");
  assert.equal(executionCentsPerFilledUnit(800, 10, 0), "Unavailable");
  assert.equal(executionCentsPerFilledUnit(null, 10, 1000), "Unavailable");
  assert.equal(executionCentsPerFilledUnit(800, null, 1000), "Unavailable");
  assert.equal(executionCentsPerFilledUnit(800, 10, null), "Unavailable");
  assert.equal(executionCentsPerFilledUnit(8e15, 10, 1e12), "40000.0000");
});
