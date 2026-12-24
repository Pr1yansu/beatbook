import "server-only";

const API_URL = process.env.API_URL ?? "http://localhost:8080";

/** Free hosting stops the API when nobody uses it, and it needs a while to start again. */
const TIMEOUT = 45_000;

export function callBackend(path: string, init: RequestInit = {}, accessToken?: string) {
  const headers = new Headers(init.headers);
  headers.set("Content-Type", "application/json");
  if (accessToken) {
    headers.set("Authorization", `Bearer ${accessToken}`);
  }
  return fetch(API_URL + path, { ...init, headers, cache: "no-store", signal: AbortSignal.timeout(TIMEOUT) });
}

export function problem(status: number, detail: string) {
  return Response.json({ status, detail }, { status });
}

export function backendUnreachable() {
  return problem(503, "Beatbook cannot be reached right now. Try again in a minute.");
}

/** Browsers always send Origin with a change, so another site cannot use the person's cookies. */
export function isFromAnotherSite(request: Request) {
  if (request.method === "GET") {
    return false;
  }
  const origin = request.headers.get("origin");
  return !origin || !URL.canParse(origin) || new URL(origin).host !== request.headers.get("host");
}
