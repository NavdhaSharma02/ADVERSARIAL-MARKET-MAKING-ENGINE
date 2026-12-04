import { chromium } from 'playwright';
import assert from 'node:assert/strict';
import fs from 'node:fs/promises';
await fs.mkdir('../results/phase2/completion/screenshots', { recursive: true });
const browser = await chromium.launch({headless: true, executablePath: process.env.PLAYWRIGHT_CHROMIUM_EXECUTABLE_PATH});
const page = await browser.newPage({viewport: {width: 1440, height: 1000}});
const checks = [], errors = [];
page.on('pageerror', e => errors.push(e.message));
try {
  await page.goto('http://127.0.0.1:13003');
  await page.getByText('Engine connected', {exact:true}).waitFor();
  for (const strategy of ['ADAPTIVE_V2', 'ADAPTIVE_SIDE_AWARE']) {
    await page.getByRole('button', {name:/Reset/}).click();
    await page.waitForFunction(async () => (await (await fetch('/api/state')).json()).status === 'IDLE');
    await page.getByRole('button', {name: /Strategy Laboratory/}).first().click();
    await page.locator('label').filter({hasText:/^Strategy/}).locator('select').selectOption(strategy);
    await page.getByLabel('Liquidity model').selectOption('PERSISTENT_V2');
    await page.getByLabel('Trend direction').selectOption('-1');
    await page.getByLabel('Queue preservation').selectOption('true');
    await page.getByLabel('External cancellation probability').fill('0.25');
    await page.getByLabel('External order lifetime').fill('45');
    await page.getByLabel('External repricing threshold').fill('12');
    await page.getByLabel('Opposing arrivals per step').fill('5');
    await page.getByLabel('Competitor placement latency').fill('3');
    await page.getByLabel('Competitor cancellation latency').fill('7');
    await page.getByLabel('Symmetric spread defense').selectOption('true');
    if (strategy === 'ADAPTIVE_V2') await page.getByLabel('Defense coefficient').fill('4');
    else await page.getByLabel('Halve size above adverse ticks').fill('1');
    await page.getByLabel('Duration (steps)', {exact:true}).fill('100');
    const response = page.waitForResponse(r => r.url().endsWith('/api/run') && r.request().method() === 'POST');
    await page.getByRole('button', {name:/Run experiment/}).click();
    const reply = await response;
    assert.ok(reply.ok());
    const submitted = reply.request().postDataJSON();
    assert.equal(submitted.strategy, strategy);
    assert.equal(submitted.marketModel, 'PERSISTENT_V2');
    assert.equal(submitted.trendDirection, -1);
    assert.equal(submitted.preserveQueue, true);
    assert.equal(submitted.cancellationProbability, 0.25);
    assert.equal(submitted.externalTtl, 45);
    assert.equal(submitted.repricingTicks, 12);
    assert.equal(submitted.arrivalsPerStep, 5);
    assert.equal(submitted.competitorPlacementLatency, 3);
    assert.equal(submitted.competitorCancellationLatency, 7);
    assert.equal(submitted.symmetricDefense, true);
    if (strategy === 'ADAPTIVE_V2') assert.equal(submitted.adaptiveV2.defenseCoefficient, 4);
    else assert.equal(submitted.adverseThresholds.halveTicks, 1);
    let state;
    for (let attempt = 0; attempt < 200; attempt++) {
      state = await (await page.request.get('http://127.0.0.1:13003/api/state')).json();
      if (state.status === 'COMPLETED' && state.snapshot?.step === 100 && state.config?.strategy === strategy) break;
      await page.waitForTimeout(50);
    }
    assert.equal(state.snapshot.step, 100);
    assert.ok(state.diagnostics.phase2.publicAttribution);
    checks.push(`${strategy} configured and completed`);
    await page.getByRole('button', {name:/Overview/}).first().click();
    await page.getByRole('heading', {name:'Exact P&L attribution'}).waitFor();
    await page.screenshot({path:`../results/phase2/completion/screenshots/completion-${strategy.toLowerCase()}-overview.png`,fullPage:true});
  }
  await page.getByRole('button', {name:/Analytics/}).first().click();
  await page.getByRole('heading', {name:'Saved Phase II experiments'}).waitFor();
  await page.getByText('adaptive_side_aware', {exact:true}).waitFor();
  await page.screenshot({path:'../results/phase2/completion/screenshots/completion-phase2-analytics.png',fullPage:true});
  checks.push('actual saved screening evidence displayed');
  assert.deepEqual(errors, []);
  await fs.writeFile('../results/phase2/completion/candidates-browser-qa.json',JSON.stringify({checks,errors},null,2));
} finally {await browser.close();}
