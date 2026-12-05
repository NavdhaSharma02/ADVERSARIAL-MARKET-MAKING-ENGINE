import { createHash, createHmac, randomBytes, timingSafeEqual } from "node:crypto";
import type { NextRequest } from "next/server";

export const localDemo = () =>
  process.env.AMME_LOCAL_DEMO === "true" && !process.env.VERCEL &&
  !process.env.DEMO_ACCESS_PASSWORD && !process.env.AMME_API_TOKEN;
export const cookieName = () => process.env.NODE_ENV === "production"
  ? "__Host-amme_demo_session" : "amme_demo_session";
export const cookieOptions = () => ({
  httpOnly: true, secure: process.env.NODE_ENV === "production",
  sameSite: "strict" as const, path: "/",
});

export function sameOrigin(req: NextRequest) {
  const host = req.headers.get("host");
  const scheme = process.env.VERCEL ? "https:" : req.nextUrl.protocol;
  return !!host && req.headers.get("origin") === `${scheme}//${host}`;
}

export function equal(a: string, b: string) {
  const digest = (value: string) => createHash("sha256").update(value).digest();
  return timingSafeEqual(digest(a), digest(b));
}

export function demoConfigured() {
  const password = process.env.DEMO_ACCESS_PASSWORD;
  return !!password && password.length >= 16 && password.length <= 256 &&
    (process.env.SESSION_SECRET?.length ?? 0) >= 32 &&
    /^[A-Za-z0-9_-]{32,256}$/.test(process.env.AMME_API_TOKEN ?? "");
}

function sign(payload: string) {
  return createHmac("sha256", process.env.SESSION_SECRET!).update(payload).digest("base64url");
}

export function newSession() {
  const expires = new Date(Date.now() + 60 * 60_000);
  const csrf = randomBytes(24).toString("base64url");
  const payload = `${expires.getTime()}.${csrf}`;
  return { csrf, expires, value: `${payload}.${sign(payload)}` };
}

export function validSession(req: NextRequest) {
  if (localDemo()) return "local";
  if (!demoConfigured()) return null;
  const value = req.cookies.get(cookieName())?.value;
  if (!value || !/^\d{13}\.[\w-]{32}\.[\w-]{43}$/.test(value)) return null;
  const [expires, csrf, signature] = value.split(".");
  return Number(expires) > Date.now() && equal(signature, sign(`${expires}.${csrf}`))
    ? csrf : null;
}

export async function readJsonBody(req: NextRequest, limit: number) {
  if (req.headers.get("content-type")?.split(";")[0] !== "application/json")
    throw new Error("Expected JSON");
  const reader = req.body?.getReader();
  if (!reader) throw new Error("Expected request body");
  const buffer = Buffer.alloc(limit);
  let size = 0;
  try {
    for (;;) {
      const { done, value } = await reader.read();
      if (done) break;
      if (size + value.length > limit) throw new Error("Request is too large");
      buffer.set(value, size);
      size += value.length;
    }
    return buffer.subarray(0, size).toString("utf8");
  } finally {
    void reader.cancel().catch(() => {});
  }
}
