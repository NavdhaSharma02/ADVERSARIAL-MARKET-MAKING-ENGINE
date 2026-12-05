import { NextRequest, NextResponse } from "next/server";
import { localDemo, readJsonBody, sameOrigin, validSession } from "../../../lib/demo-session";

export const runtime = "nodejs";
export const dynamic = "force-dynamic";
export const maxDuration = 60;

const reads = new Set(["health", "state", "export", "stream"]);
const writes = new Set(["run", "control", "compare"]);
const cache = { "Cache-Control": "no-store, no-transform" };
type Context = { params: Promise<{ path: string[] }> };

function error(message: string, status: number) {
  return NextResponse.json({ error: message }, { status, headers: cache });
}

async function proxy(req: NextRequest, context: Context) {
  const { path } = await context.params;
  const write = req.method === "POST";
  if (path.length !== 1 || !(write ? writes : reads).has(path[0]) || req.nextUrl.search)
    return error("Unknown live endpoint", 404);
  const csrf = validSession(req);
  if (!csrf) return error("Live demo login required", 401);
  if (write && (!sameOrigin(req) || req.headers.get("x-csrf-token") !== csrf))
    return error("CSRF check failed", 403);
  let target: URL;
  try {
    const backend = new URL(process.env.BACKEND_URL || (localDemo() ? "http://127.0.0.1:8080" : ""));
    if (backend.username || backend.password || backend.pathname !== "/" ||
        backend.search || backend.hash || !["http:", "https:"].includes(backend.protocol) ||
        (process.env.VERCEL && backend.protocol !== "https:")) throw new Error();
    target = new URL(`/api/${path[0]}`, backend);
  } catch { return error("Live backend is unavailable", 503); }

  const headers = new Headers();
  if (!localDemo()) headers.set("Authorization", `Bearer ${process.env.AMME_API_TOKEN}`);
  if (path[0] === "stream") headers.set("Accept", "text/event-stream");
  let body: string | undefined;
  if (write) {
    try { body = await readJsonBody(req, 8192); }
    catch { return error("Expected JSON up to 8 KiB", 400); }
    headers.set("Content-Type", "application/json");
  }
  try {
    const upstream = await fetch(target, {
      method: req.method, headers, body, cache: "no-store", redirect: "error",
      signal: AbortSignal.any([req.signal, AbortSignal.timeout(localDemo() ? 55_000 : 45_000)]),
    });
    if (upstream.status === 401) return error("Live backend authorization failed", 502);
    if ([502, 503, 504].includes(upstream.status)) {
      await upstream.body?.cancel();
      return error("The engine may be starting. Try again shortly.", 503);
    }
    const responseHeaders = new Headers(cache);
    for (const key of ["content-type", "content-disposition", "retry-after"]) {
      const value = upstream.headers.get(key);
      if (value) responseHeaders.set(key, value);
    }
    return new NextResponse(upstream.body, { status: upstream.status, headers: responseHeaders });
  } catch {
    return error("The engine may be starting. Try again shortly.", 503);
  }
}

export const GET = proxy;
export const POST = proxy;
