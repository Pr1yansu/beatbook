import { backendUnreachable, callBackend, isFromAnotherSite, problem } from "@/server/backend";
import { saveSession } from "@/server/session";

/** Signs a visitor in as somebody of the demo company. No number is remembered, because it isn't theirs. */
export async function POST(request: Request) {
  if (isFromAnotherSite(request)) {
    return problem(403, "This request came from another site");
  }

  try {
    const { role } = await request.json();
    const response = await callBackend("/auth/demo", { method: "POST", body: JSON.stringify({ role }) });
    if (!response.ok) {
      // While free hosting wakes the API up, its own error page answers. The visitor's page tries again then.
      return response.status < 500 ? problem(response.status, "There is no demo on this server.") : backendUnreachable();
    }
    const { user, ...tokens } = await response.json();
    await saveSession(tokens);
    return Response.json(user);
  } catch {
    return backendUnreachable();
  }
}
