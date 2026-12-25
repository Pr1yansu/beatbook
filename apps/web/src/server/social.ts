import "server-only";
import { createHash, randomBytes } from "node:crypto";
import { cookies } from "next/headers";
import { callBackend } from "./backend";

/** The secret of one attempt. Without it, what comes back from Google is worth nothing. */
const ATTEMPT = "beatbook_attempt";
/** An account that nobody has connected yet. It waits for the person to sign in with their PIN. */
const WAITING = "beatbook_waiting";

const TEN_MINUTES = 10 * 60;

export type Waiting = { connect: string; provider: string; label: string };
type Attempt = { verifier: string; from: "login" | "register" | "account" };

/** Browsers open this address themselves, so it can differ from the one this server uses. */
const publicApi = () => process.env.API_PUBLIC_URL ?? process.env.API_URL ?? "http://localhost:8080";

async function remember(name: string, value: object) {
  (await cookies()).set(name, JSON.stringify(value), {
    httpOnly: true,
    secure: process.env.NODE_ENV === "production",
    sameSite: "lax",
    path: "/",
    maxAge: TEN_MINUTES,
  });
}

async function recall<T>(name: string): Promise<T | null> {
  try {
    return JSON.parse((await cookies()).get(name)?.value ?? "null");
  } catch {
    return null;
  }
}

/** Remembers a new attempt and returns where the browser goes next. */
export async function startAttempt(provider: string, from: Attempt["from"]): Promise<string> {
  const verifier = randomBytes(32).toString("base64url");
  await remember(ATTEMPT, { verifier, from });
  const challenge = createHash("sha256").update(verifier).digest("base64url");
  return `${publicApi()}/auth/social/${encodeURIComponent(provider)}/start?client=web&challenge=${challenge}`;
}

export async function takeAttempt(): Promise<Attempt | null> {
  const attempt = await recall<Attempt>(ATTEMPT);
  (await cookies()).delete(ATTEMPT);
  return attempt;
}

export const wait = (account: Waiting) => remember(WAITING, account);
export const readWaiting = () => recall<Waiting>(WAITING);
export const stopWaiting = async () => void (await cookies()).delete(WAITING);

/** The ways to sign in that are set up. None when the API can't be reached, because the PIN needs no list. */
export async function readProviders(): Promise<string[]> {
  const response = await callBackend("/auth/social");
  return response.ok ? response.json() : [];
}

/** Relative, because behind a proxy this server does not know its own address. */
export const goTo = (path: string) => new Response(null, { status: 303, headers: { Location: path, "Cache-Control": "no-store" } });
