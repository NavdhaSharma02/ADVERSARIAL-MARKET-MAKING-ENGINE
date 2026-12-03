import test from "node:test";
import assert from "node:assert/strict";
import { money, percent, netPnl } from "../lib/types.ts";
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
