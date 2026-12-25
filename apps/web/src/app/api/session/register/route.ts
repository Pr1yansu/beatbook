import { backendUnreachable, callBackend, isFromAnotherSite, problem } from "@/server/backend";
import { dropReceipt, keepReceipt, readReceipt } from "@/server/register";
import { rememberNumber, saveSession } from "@/server/session";
import { readWaiting, stopWaiting } from "@/server/social";

const post = (path: string, body: object) => callBackend(path, { method: "POST", body: JSON.stringify(body) });

/** What has become of the company this browser registered. */
export async function GET() {
  const receipt = await readReceipt();
  if (!receipt) {
    return Response.json(null);
  }
  try {
    const response = await post("/auth/register/progress", { receipt });
    if (response.status === 404) {
      await dropReceipt();
      return Response.json(null);
    }
    return new Response(response.body, { status: response.status, headers: { "Content-Type": "application/json" } });
  } catch {
    return backendUnreachable();
  }
}

export async function POST(request: Request) {
  if (isFromAnotherSite(request)) {
    return problem(403, "This request came from another site");
  }
  try {
    const { company, name, phone, pin } = await request.json();
    const connect = (await readWaiting())?.connect;
    const response = await post("/auth/register", { company, name, phone, pin, connect });
    if (response.status === 410) {
      await stopWaiting();
      return problem(410, "That took too long, so your account was not kept. Choose it again, or register without it.");
    }
    if (!response.ok) {
      return new Response(response.body, {
        status: response.status,
        headers: { "Content-Type": "application/problem+json" },
      });
    }

    const { receipt, session } = await response.json();
    await stopWaiting();
    if (session) {
      await saveSession(session);
    } else {
      await keepReceipt(receipt);
    }
    await rememberNumber(phone);
    return Response.json({ open: session !== null });
  } catch {
    return backendUnreachable();
  }
}
