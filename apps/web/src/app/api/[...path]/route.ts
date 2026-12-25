import type { NextRequest } from "next/server";
import { backendUnreachable, isFromAnotherSite, problem } from "@/server/backend";
import { callAsPerson } from "@/server/person";
import { PausedError } from "@/server/session";

/** The only parts of the API a browser may reach. Login goes through /api/session instead. */
const ALLOWED = new Set([
  "me",
  "company",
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
  "platform",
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

  const target = "/" + path.map(encodeURIComponent).join("/") + request.nextUrl.search;
  const init = { method: request.method, body: request.method === "GET" ? undefined : await request.text() };

  try {
    const response = await callAsPerson(target, init);
    if (!response) {
      return problem(401, "Please sign in again");
    }

    return new Response(response.body, {
      status: response.status,
      headers: {
        "Content-Type": response.headers.get("Content-Type") ?? "application/json",
        "Cache-Control": "no-store",
      },
    });
  } catch (error) {
    // Their next page is the one to sign in on, where the PIN gets the same answer.
    return error instanceof PausedError ? problem(401, error.message) : backendUnreachable();
  }
}

export { forward as GET, forward as POST, forward as PUT, forward as DELETE };
