import { NextRequest, NextResponse } from "next/server";
import {
  cookieName, cookieOptions, demoConfigured, equal, newSession, readJsonBody, sameOrigin,
} from "../../../lib/demo-session";

export const runtime = "nodejs";
export const maxDuration = 10;
const headers = { "Cache-Control": "no-store" };
let attempts = 0;
let windowStart = 0;

export async function POST(req: NextRequest) {
  if (!sameOrigin(req)) return NextResponse.json({ error: "Invalid origin" }, { status: 403, headers });
  if (!demoConfigured()) return NextResponse.json({ error: "Demo access is unavailable" }, { status: 503, headers });
  if (Date.now() - windowStart >= 60_000) {
    attempts = 0;
    windowStart = Date.now();
  }
  if (++attempts > 12) {
    return NextResponse.json({ error: "Too many login attempts" },
      { status: 429, headers: { ...headers, "Retry-After": "60" } });
  }
  let password: unknown;
  try { password = JSON.parse(await readJsonBody(req, 2048))?.password; }
  catch { return NextResponse.json({ error: "Invalid request" }, { status: 400, headers }); }
  if (typeof password !== "string" || password.length > 256 ||
      !equal(password, process.env.DEMO_ACCESS_PASSWORD!)) {
    return NextResponse.json({ error: "Invalid password" }, { status: 401, headers });
  }
  const { csrf, expires, value } = newSession();
  const response = NextResponse.json({ csrf }, { headers });
  response.cookies.set(cookieName(), value, { ...cookieOptions(), expires });
  return response;
}
