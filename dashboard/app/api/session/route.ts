import { NextRequest, NextResponse } from "next/server";
import { cookieName, cookieOptions, localDemo, sameOrigin, validSession } from "../../../lib/demo-session";

export const runtime = "nodejs";
const headers = { "Cache-Control": "no-store" };

export function GET(req: NextRequest) {
  return NextResponse.json({ csrf: validSession(req), local: localDemo() }, { headers });
}

export function DELETE(req: NextRequest) {
  const csrf = validSession(req);
  if (!sameOrigin(req) || (csrf && req.headers.get("x-csrf-token") !== csrf))
    return NextResponse.json({ error: "Invalid session or origin" }, { status: 403, headers });
  const response = NextResponse.json({ ok: true }, { headers });
  response.cookies.set(cookieName(), "", { ...cookieOptions(), maxAge: 0 });
  return response;
}
