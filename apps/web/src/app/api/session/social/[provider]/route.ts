import type { NextRequest } from "next/server";
import { goTo, startAttempt } from "@/server/social";

/** The first step of "Continue with Google". The browser leaves from here. */
export async function GET(request: NextRequest, { params }: RouteContext<"/api/session/social/[provider]">) {
  const { provider } = await params;
  const from = request.nextUrl.searchParams.get("from") === "account" ? "account" : "login";
  return goTo(await startAttempt(provider, from));
}
