import { backendUnreachable, callBackend, isFromAnotherSite, problem } from "@/server/backend";
import { clearSession, readSession, saveSession } from "@/server/session";

export async function POST(request: Request) {
  if (isFromAnotherSite(request)) {
    return problem(403, "This request came from another site");
  }

  try {
    const response = await callBackend("/auth/login", { method: "POST", body: await request.text() });
    if (!response.ok) {
      return new Response(response.body, {
        status: response.status,
        headers: { "Content-Type": "application/problem+json" },
      });
    }

    const { user, ...tokens } = await response.json();
    await saveSession(tokens);
    return Response.json(user);
  } catch {
    return backendUnreachable();
  }
}

export async function DELETE(request: Request) {
  if (isFromAnotherSite(request)) {
    return problem(403, "This request came from another site");
  }

  const { refreshToken } = await readSession();
  await clearSession();
  if (refreshToken) {
    // The browser is signed out either way. An unreachable API only means the token expires by itself.
    await callBackend("/auth/logout", { method: "POST", body: JSON.stringify({ refreshToken }) }).catch(() => {});
  }
  return new Response(null, { status: 204 });
}
