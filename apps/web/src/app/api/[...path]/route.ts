import type { NextRequest } from "next/server";
import { backendUnreachable, callBackend, isFromAnotherSite, problem } from "@/server/backend";
import { readSession, renewSession } from "@/server/session";

/** The only parts of the API a browser may reach. Login goes through /api/session instead. */
const ALLOWED = new Set([
  "me",
  "reps",
  "people",
  "leads",
  "customers",
  "visits",
  "orders",
  "products",
  "reports",
  "conflicts",
  "chaos",
  "notifications",
]);

/** Passes the browser's calls to the API, adding the access token the browser never sees. */
async function forward(request: NextRequest, { params }: RouteContext<"/api/[...path]">) {
  const { path } = await params;
  if (!ALLOWED.has(path[0]) || path.some((part) => part === "." || part === "..")) {
    return problem(404, "Not found");
  }
  if (isFromAnotherSite(request)) {
    return problem(403, "This request came from another site");
  }

  const { accessToken, refreshToken } = await readSession();
  if (!refreshToken) {
    return problem(401, "Please sign in");
  }

  const target = "/" + path.map(encodeURIComponent).join("/") + request.nextUrl.search;
  const init = { method: request.method, body: request.method === "GET" ? undefined : await request.text() };

  try {
    let response = await callBackend(target, init, accessToken);
    if (response.status === 401) {
      const renewed = await renewSession(refreshToken);
      if (!renewed) {
        return problem(401, "Please sign in again");
      }
      response = await callBackend(target, init, renewed);
    }

    return new Response(response.body, {
      status: response.status,
      headers: {
        "Content-Type": response.headers.get("Content-Type") ?? "application/json",
        "Cache-Control": "no-store",
      },
    });
  } catch {
    return backendUnreachable();
  }
}

export { forward as GET, forward as POST, forward as PUT };
