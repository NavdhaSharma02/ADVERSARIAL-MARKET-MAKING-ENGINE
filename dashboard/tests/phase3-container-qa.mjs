import { chromium } from "playwright";
import AxeBuilder from "@axe-core/playwright";
import assert from "node:assert/strict";
import fs from "node:fs/promises";
const baseUrl = process.env.AMME_BASE_URL ?? "http://127.0.0.1:3000";
const out = process.env.AMME_QA_OUT ?? "../deliverables/screenshots";
const reportPath = process.env.AMME_QA_REPORT ?? "../deliverables/browser-qa.json";
await fs.mkdir(out, { recursive: true });
const browser = await chromium.launch({
  headless: true,
  executablePath: process.env.PLAYWRIGHT_CHROMIUM_EXECUTABLE_PATH,
});
const context = await browser.newContext({
  viewport: { width: 1440, height: 1000 },
});
const page = await context.newPage();
const errors = [],
  checks = [],
  axe = [];
page.on("pageerror", (e) => errors.push(e.message));
page.on("console", (message) => { if (message.type() === "error") errors.push(message.text()); });
const state = async () =>
  await (await page.request.get(`${baseUrl}/api/state`)).json();
const waitStatus = async (status) => {
  for (let i = 0; i < 400; i++) {
    const s = await state();
    if (s.status === status) return s;
    await page.waitForTimeout(50);
  }
  throw Error("Timed out waiting for " + status);
};
const nav = async (name) => {
  await page
    .getByRole("button", { name: new RegExp(name) })
    .first()
    .click();
  await page.getByRole("heading", { name, exact: true }).waitFor();
};
try {
  await page.goto(baseUrl);
  assert.equal(await page.title(), "Adversarial Market-Making Engine");
  await page.getByRole("link", { name: "Adversarial Market-Making Engine home" }).waitFor();
  const favicon = await page.request.get(`${baseUrl}/amme-mark.svg`);
  assert.equal(favicon.status(), 200);
  checks.push("Full AMME name, navigation label and market-signal favicon");
  const skipLink = page.locator(".skip-link");
  await page.keyboard.press("Tab");
  assert.equal(await skipLink.evaluate((el) => document.activeElement === el), true);
  assert.equal(await skipLink.evaluate((el) => getComputedStyle(el).top), "12px");
  await page.keyboard.press("Tab");
  assert.equal(await page.locator(".brand").evaluate((el) => document.activeElement === el), true);
  checks.push("keyboard order exposes visible skip link and brand navigation");
  await page.goto(baseUrl);
  await page.getByText("Engine connected", { exact: true }).waitFor();
  checks.push("REST/SSE connected");
  await page.getByRole("button", { name: /Reset/ }).click();
  const resetState = await state();
  assert.equal(resetState.status, "IDLE");
  assert.equal(resetState.runOptions.strategyPreset, "PHASE3_PROMOTED_ADAPTIVE_V2");
  assert.equal(resetState.runOptions.candidateA.betaW, 1);
  assert.equal(resetState.runOptions.candidateA.baseQuantity, 3);
  assert.equal(resetState.runOptions.features.preserveQueue, true);
  assert.equal(resetState.runOptions.features.maximumRetainedQuoteAge, 10);
  checks.push("backend idle/reset state exposes frozen promoted parameters");
  await nav("Strategy Laboratory");
  await page.screenshot({ path: `${out}/09-promoted-configuration.png`, fullPage: true });
  const defenseCheckbox = page.locator("label.checkbox").getByRole("checkbox");
  await defenseCheckbox.uncheck();
  await page.getByText("Custom ADAPTIVE_V2 configuration · not the frozen preset", { exact: true }).waitFor();
  const directionalSelect = page.locator("label").filter({ hasText: "Directional spread defense" }).locator("select");
  await directionalSelect.selectOption("true");
  assert.equal(await directionalSelect.inputValue(), "true");
  await defenseCheckbox.check();
  await page.getByText("PHASE3_PROMOTED_ADAPTIVE_V2 · frozen preset", { exact: true }).waitFor();
  await page.getByLabel("Duration (steps)", { exact: true }).fill("5");
  await page.waitForTimeout(250);
  assert.equal(
    await page.getByRole("button", { name: /Run experiment/ }).isDisabled(),
    true,
  );
  checks.push("invalid configuration blocked");
  await page.getByLabel("Duration (steps)", { exact: true }).fill("2000");
  await page.getByLabel("Random seed", { exact: true }).fill("4242");
  const strategySelect = page.locator("select").filter({ has: page.locator('option[value="ADAPTIVE_FIXED"]') }).first();
  assert.ok((await strategySelect.locator("option").allTextContents()).some((text) => text.includes("Adaptive fixed")));
  assert.equal(await strategySelect.inputValue(), "ADAPTIVE_V2");
  await page.getByText("PHASE3_PROMOTED_ADAPTIVE_V2 · frozen preset", { exact: true }).waitFor();
  assert.equal(await page.getByLabel("Weighted-touch coefficient", { exact: true }).inputValue(), "1");
  assert.equal(await page.getByLabel("Inventory coefficient", { exact: true }).inputValue(), "0.24");
  assert.equal(await page.getByLabel("Maximum retained quote age", { exact: true }).inputValue(), "10");
  assert.equal(
    await page
      .locator("label")
      .filter({ hasText: "Queue preservation" })
      .locator("select")
      .inputValue(),
    "true",
  );
  checks.push("promoted strategy is selected by default and ADAPTIVE_FIXED is selectable");
  await page.getByLabel("Fee (basis points)", { exact: true }).fill("2");
  await page.getByLabel("Opposing flow").selectOption("INFORMED");
  await page.getByLabel("Risk aversion", { exact: true }).fill("0.1");
  await page.getByRole("button", { name: /Run experiment/ }).click();
  await waitStatus("RUNNING");
  await page.getByRole("button", { name: /Pause/ }).click();
  const paused = await waitStatus("PAUSED");
  await page.waitForTimeout(120);
  assert.equal((await state()).snapshot.step, paused.snapshot.step);
  checks.push("pause holds virtual time");
  assert.equal(paused.runOptions.riskAversion, 0.1);
  assert.equal(paused.runOptions.opponentWeights.INFORMED, 1);
  assert.equal(paused.runOptions.candidateA.betaW, 1);
  assert.equal(paused.runOptions.candidateA.inventoryCoefficient, 0.24);
  assert.equal(paused.runOptions.features.maximumRetainedQuoteAge, 10);
  assert.equal(paused.runOptions.strategyPreset, "CUSTOM_ADAPTIVE_V2");
  await page.getByText("Custom ADAPTIVE_V2 configuration · not the frozen preset", { exact: true }).waitFor();
  checks.push("opponent and strategy options reached core");
  await page.getByRole("button", { name: /Resume/ }).click();
  await waitStatus("RUNNING");
  await page.getByRole("button", { name: /Stop/ }).click();
  const stopped = await waitStatus("STOPPED");
  assert.equal(stopped.snapshot.reservedCash, 0);
  assert.equal(stopped.snapshot.reservedInventory, 0);
  assert.equal(stopped.snapshot.activeOrders.length, 0);
  checks.push("resume and stop");
  await nav("Execution Audit & Replay");
  await page.getByRole("button", { name: /Replay in engine/ }).click();
  const done = await waitStatus("COMPLETED");
  assert.equal(done.snapshot.step, 2000);
  checks.push("deterministic engine replay completes");
  await page.waitForTimeout(500);
  await page.getByRole("button", { name: /Reset/ }).click();
  await page.getByRole("button", { name: /Run simulation/ }).click();
  const promotedSample = await waitStatus("COMPLETED");
  assert.equal(promotedSample.summary.volume, 505);
  assert.equal(promotedSample.summary.pnl, -2856);
  assert.equal(promotedSample.runOptions.strategyPreset, "PHASE3_PROMOTED_ADAPTIVE_V2");
  checks.push("default sample remains -2856 cents and 505 fills under the frozen preset");
  for (const name of [
    "Trading Overview",
    "Market Terminal",
    "Strategy Laboratory",
    "Market Intelligence",
    "Risk & Exposure",
    "Performance Analytics",
    "Execution Audit & Replay",
  ]) {
    await nav(name);
    await page.waitForTimeout(200);
    assert.equal(await page.locator("h1").innerText(), name);
    const shotName = ({
      "Trading Overview": "01-trading-overview.png",
      "Market Terminal": "02-market-terminal.png",
      "Strategy Laboratory": "03-strategy-laboratory.png",
      "Market Intelligence": "04-market-intelligence.png",
      "Risk & Exposure": "05-risk-and-exposure.png",
      "Performance Analytics": "06-performance-analytics.png",
      "Execution Audit & Replay": "07-execution-audit.png",
    })[name];
    await page.screenshot({ path: `${out}/${shotName}`, fullPage: true });
    const a = await new AxeBuilder({ page })
      .withTags(["wcag2a", "wcag2aa", "wcag21aa"])
      .analyze();
    axe.push({
      view: name,
      violations: a.violations.map((v) => ({
        id: v.id,
        impact: v.impact,
        description: v.description,
        nodes: v.nodes.length,
      })),
    });
    if (name === "Performance Analytics") {
      await page
        .getByRole("heading", {
          name: "Phase III validation and held-out decision",
          exact: true,
        })
        .waitFor();
      const reportText = (await page.locator("body").innerText()).toLowerCase();
      assert.ok(reportText.includes("phase iii validation and held-out decision"));
      assert.ok(reportText.includes("promote"));
      assert.ok(reportText.includes("absolute profitability not established"));
      assert.ok(reportText.includes("trending"));
      assert.ok(reportText.includes("total filled quantity"));
      assert.ok(reportText.includes("normal-scenario filled quantity"));
      assert.ok((await page.locator('tr[aria-selected="true"]').count()) >= 1);
      assert.ok(reportText.includes("public net execution (cents / filled unit)"));
      assert.ok(reportText.includes("exogenous net execution (cents / filled unit)"));
      checks.push("actual validation gates, final outcome, concentration and absolute P&L disclosure");
      checks.push("Phase II doubled-cent conversion labels and selected candidate row");
    }
  }
  checks.push("seven views and actual screenshots");
  await nav("Trading Overview");
  const actual = await state();
  const expected = ((actual.snapshot.equity - 1500000) / 100).toLocaleString(
    "en-US",
    { minimumFractionDigits: 2, maximumFractionDigits: 2 },
  );
  assert.ok((await page.locator("body").innerText()).includes(expected));
  checks.push("displayed net P&L reconciles to equity");
  await nav("Strategy Laboratory");
  await page.getByLabel("Duration (steps)", { exact: true }).fill("100");
  await page
    .getByRole("button", { name: "Compare all five strategies" })
    .click();
  await page
    .getByText("Actual engine summaries", { exact: false })
    .first()
    .waitFor()
    .catch(() => {});
  await page.waitForFunction(
    () => document.body.innerText.includes("Final equity"),
    { timeout: 30000 },
  );
  checks.push("five strategy comparison");
  await nav("Execution Audit & Replay");
  const slider = page.getByRole("slider");
  await slider.fill("0");
  checks.push("historical snapshot slider");
  const search = page.getByPlaceholder(/Search|Filter/i);
  if (await search.count()) {
    await search.first().fill("REJECT");
    checks.push("event search");
    await search.first().fill("");
  }
  const download = page.waitForEvent("download");
  await page.getByRole("button", { name: /Export JSON/ }).click();
  const file = await download;
  const location = await file.path();
  const exported = JSON.parse(await fs.readFile(location, "utf8"));
  assert.ok(exported.snapshot);
  checks.push("actual JSON export");
  for (const [width, height] of [
    [375, 812],
    [768, 1024],
  ]) {
    await page.setViewportSize({ width, height });
    await nav("Trading Overview");
    await page.screenshot({
      path: `${out}/${width === 375 ? "08-mobile-dashboard.png" : "08-tablet-dashboard.png"}`,
      fullPage: true,
    });
    const overflow = await page.evaluate(
      () => document.documentElement.scrollWidth > innerWidth + 2,
    );
    assert.equal(overflow, false);
    checks.push(`responsive ${width}px no document overflow`);
  }
  await page.setViewportSize({ width: 1280, height: 900 });
  await nav("Trading Overview");
  const desktopOverflow = await page.evaluate(() => document.documentElement.scrollWidth > innerWidth + 2);
  assert.equal(desktopOverflow, false);
  checks.push("responsive 1280px no document overflow");
  await page.setViewportSize({ width: 1440, height: 1000 });
  await page.context().setOffline(true);
  await page.reload().catch(() => {});
  await page.context().setOffline(false);
  await page.getByRole("button", { name: /Reset/ }).click();
  const resetAgain = await state();
  assert.equal(resetAgain.status, "IDLE");
  assert.equal(resetAgain.runOptions.strategyPreset, "PHASE3_PROMOTED_ADAPTIVE_V2");
  checks.push("reset restores promoted preset after custom run");
  await page.goto(baseUrl);
  await page.route("**/api/**", (r) => r.abort());
  await page.reload();
  await page
    .getByText(/disconnected|Cannot load engine state|Connection lost/i)
    .first()
    .waitFor({ timeout: 15000 });
  checks.push("disconnected/error state");
  await page.screenshot({ path: `${out}/disconnected.png`, fullPage: true });
  const expectedNetworkErrors = errors.filter((message) => message.includes("net::ERR_FAILED"));
  const unexpectedErrors = errors.filter((message) => !message.includes("net::ERR_FAILED"));
  assert.deepEqual(unexpectedErrors, []);
  const report = {
    timestamp: new Date().toISOString(),
    checks,
    consoleErrors: unexpectedErrors,
    expectedErrorsFromDeliberateApiAbort: expectedNetworkErrors,
    accessibility: axe,
    visualRegression:
      "INCONCLUSIVE: first captured baseline; no previous baseline",
    manualScreenReader: "not performed",
    vitals: "not benchmarked",
    verdict: axe.some((a) => a.violations.length) ? "SHIP WITH FIXES" : "SHIP",
  };
  await fs.writeFile(
    reportPath,
    JSON.stringify(report, null, 2),
  );
  console.log(JSON.stringify(report, null, 2));
} catch (e) {
  await page
    .screenshot({ path: `${out}/qa-failure.png`, fullPage: true })
    .catch(() => {});
  await fs.writeFile(
    reportPath.replace(/\.json$/, "-failure.json"),
    JSON.stringify({ checks, errors, error: String(e) }, null, 2),
  );
  throw e;
} finally {
  await browser.close();
}
