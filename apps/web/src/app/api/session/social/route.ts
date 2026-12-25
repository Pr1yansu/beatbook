import { backendUnreachable, isFromAnotherSite, problem } from "@/server/backend";
import { readProviders, stopWaiting } from "@/server/social";

export async function GET() {
  try {
    return Response.json(await readProviders(), { headers: { "Cache-Control": "no-store" } });
  } catch {
    return backendUnreachable();
  }
}

/** The account that waits for a PIN belongs to somebody else. */
export async function DELETE(request: Request) {
  if (isFromAnotherSite(request)) {
    return problem(403, "This request came from another site");
  }
  await stopWaiting();
  return new Response(null, { status: 204 });
}
