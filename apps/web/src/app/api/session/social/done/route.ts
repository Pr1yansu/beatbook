import type { NextRequest } from "next/server";
import { callBackend } from "@/server/backend";
import { callAsPerson } from "@/server/person";
import { saveSession } from "@/server/session";
import { goTo, takeAttempt, wait } from "@/server/social";

/** The last step: the browser is back, and brings a result only this server can use. */
export async function GET(request: NextRequest) {
  const query = request.nextUrl.searchParams;
  const attempt = await takeAttempt();
  const page = attempt?.from === "account" ? "/account" : "/login";
  const result = query.get("result");
  if (!attempt || !result) {
    return goTo(`${page}?problem=${query.get("problem") === "cancelled" ? "cancelled" : "failed"}`);
  }

  const init = { method: "POST", body: JSON.stringify({ result, verifier: attempt.verifier }) };
  try {
    if (attempt.from === "account") {
      const answer = await callAsPerson("/me/accounts", init);
      return goTo(answer?.ok ? page : `${page}?problem=${answer?.status === 409 ? "taken" : "failed"}`);
    }

    const answer = await callBackend("/auth/social/session", init);
    if (!answer.ok) {
      return goTo(`${page}?problem=failed`);
    }
    const { session, unknown } = await answer.json();
    if (session) {
      await saveSession(session);
      return goTo("/");
    }

    // Somebody who is still signed in with their PIN has shown who they are already.
    const connected = await callAsPerson("/me/accounts/unknown", {
      method: "POST",
      body: JSON.stringify({ connect: unknown.connect }),
    });
    if (connected) {
      return goTo(connected.ok ? `/account?connected=${unknown.provider}` : `${page}?problem=${connected.status === 409 ? "taken" : "failed"}`);
    }
    await wait(unknown);
    return goTo(page);
  } catch {
    return goTo(`${page}?problem=failed`);
  }
}
