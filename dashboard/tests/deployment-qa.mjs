// Run against a dedicated hosted-mode test engine and production Next.js server.
import assert from "node:assert/strict";
import { chromium } from "playwright";

const dashboard = process.env.AMME_TEST_DASHBOARD;
const backend = process.env.AMME_TEST_BACKEND;
const password = process.env.DEMO_ACCESS_PASSWORD;
const token = process.env.AMME_API_TOKEN;
assert(dashboard && backend && password && token);

const browser = await chromium.launch({ executablePath: process.env.PLAYWRIGHT_CHROMIUM_EXECUTABLE_PATH });
try {
  const page = await browser.newPage();
  const liveRequests = [];
  page.on("request", (request) => {
    const url = new URL(request.url());
    if (/^\/api\/(health|state|stream|run|control|compare|export)$/.test(url.pathname))
      liveRequests.push(url.pathname);
    assert.notEqual(url.origin, backend);
    assert.equal(request.headers().authorization, undefined);
  });
  await page.goto(dashboard);
  const views = ["Trading Overview", "Market Terminal", "Strategy Laboratory",
    "Market Intelligence", "Risk & Exposure", "Performance Analytics", "Execution Audit & Replay"];
  for (const name of views) {
    await page.getByRole("navigation").getByRole("button", { name: new RegExp(name) }).click();
    await page.getByRole("heading", { name, exact: true }).waitFor();
  }
  await page.getByRole("navigation").getByRole("button", { name: /Performance Analytics/ }).click();
  await page.getByRole("link", { name: /benchmark/i }).first().waitFor();
  assert.deepEqual(liveRequests, []);
  for (const route of ["health", "state", "stream", "export"]) {
    assert.equal((await fetch(`${dashboard}/api/${route}`)).status, 401);
    assert.equal((await fetch(`${backend}/api/${route}`)).status, route === "health" ? 200 : 401);
  }
  for (const route of ["run", "compare", "control"]) {
    assert.equal((await fetch(`${backend}/api/${route}`, { method: "POST", body: "invalid" })).status, 401);
  }
  assert.equal((await fetch(`${backend}//api/state`)).status, 401);
  for (const route of ["benchmarks", "phase2", "phase3"]) {
    assert.equal((await fetch(`${backend}/api/${route}`)).status, 401);
  }
  const login = await fetch(`${dashboard}/api/demo-login`, {
    method: "POST", headers: { "Content-Type": "application/json", Origin: dashboard },
    body: JSON.stringify({ password }),
  });
  assert.equal(login.status, 200);
  const cookie = login.headers.get("set-cookie");
  assert.match(cookie, /HttpOnly/i);
  assert.match(cookie, /Secure/i);
  assert.match(cookie, /SameSite=Strict/i);
  const { csrf } = await login.json();
  const cookieHeader = cookie.split(";")[0];
  const forged = cookieHeader.slice(0, -1) + (cookieHeader.endsWith("A") ? "B" : "A");
  assert.equal((await fetch(`${dashboard}/api/state`, { headers: { Cookie: forged } })).status, 401);
  const post = (route, body, headers = {}) => fetch(`${dashboard}/api/${route}`, {
    method: "POST", body: JSON.stringify(body),
    headers: { Cookie: cookieHeader, Origin: dashboard, "Content-Type": "application/json", ...headers },
  });
  assert.equal((await post("run", {})).status, 403);
  assert.equal((await post("run", {}, { "X-CSRF-Token": csrf, Origin: "https://invalid.example" })).status, 403);
  assert.equal((await post("run", "x".repeat(8200), { "X-CSRF-Token": csrf })).status, 400);
  assert.equal((await fetch(`${dashboard}/api/benchmarks`, { headers: { Cookie: cookieHeader } })).status, 404);

  await page.getByLabel("Live demo password").fill(password);
  await page.getByRole("button", { name: "Sign in" }).click();
  await page.getByRole("button", { name: "Connect live engine" }).waitFor();
  assert.deepEqual(liveRequests, []);
  // Inject the first connection failure, as seen when a cold instance has not answered.
  let streamAttempts = 0;
  await page.route("**/api/stream", (route) => ++streamAttempts === 1
    ? route.fulfill({ status: 503 }) : route.continue());
  await page.getByRole("button", { name: "Connect live engine" }).click();
  await page.getByText("Live engine · shared demo").waitFor({ timeout: 20_000 });
  assert.equal(streamAttempts, 2);
  await page.getByRole("button", { name: "Run simulation" }).first().click();
  await page.getByText("Completed", { exact: true }).first().waitFor({ timeout: 30_000 });
  for (const name of views) {
    await page.getByRole("navigation").getByRole("button", { name: new RegExp(name) }).click();
    await page.getByRole("heading", { name, exact: true }).waitFor();
  }
  await page.getByRole("button", { name: "Disconnect", exact: true }).click();
  await page.getByRole("button", { name: "Reconnect", exact: true }).waitFor();
  assert.equal(streamAttempts, 2);
  await page.getByRole("button", { name: "Sign out" }).click();
  await page.getByLabel("Live demo password").waitFor();
  assert.equal((await page.request.get(`${dashboard}/api/state`)).status(), 401);

  const statuses = await Promise.all(Array.from({ length: 48 }, async (_, i) => {
    const response = await fetch(`${backend}/api/does-not-exist`, {
      headers: { Authorization: `Bearer ${token}`, "X-Forwarded-For": `192.0.2.${i}` },
    });
    await response.arrayBuffer();
    return response.status;
  }));
  assert(statuses.includes(429));
  console.log(JSON.stringify({ publicViews: 7, liveViews: 7, initialLiveRequests: 0,
    streamAttempts, csrf: "passed", directBypass: "passed", rateLimit: "passed" }));
} finally {
  await browser.close();
}
