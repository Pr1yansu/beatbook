import "server-only";
import { cookies } from "next/headers";
import { callBackend } from "./backend";

/** Both tokens live in httpOnly cookies, so no script on the page can read them. */
const ACCESS = "beatbook_access";
const REFRESH = "beatbook_refresh";
/** Who used their PIN here last. Stays after signing out, so they don't have to type their number to connect an account. */
const NUMBER = "beatbook_number";

const THIRTY_DAYS = 30 * 24 * 60 * 60;

type Tokens = { accessToken: string; refreshToken: string };

const options = {
  httpOnly: true,
  secure: process.env.NODE_ENV === "production",
  sameSite: "lax",
  path: "/",
  maxAge: THIRTY_DAYS,
} as const;

export const rememberNumber = async (phone: string) => void (await cookies()).set(NUMBER, phone, options);
export const readNumber = async () => (await cookies()).get(NUMBER)?.value;

export async function saveSession({ accessToken, refreshToken }: Tokens) {
  const store = await cookies();
  store.set(ACCESS, accessToken, options);
  store.set(REFRESH, refreshToken, options);
}

export async function clearSession() {
  const store = await cookies();
  store.delete(ACCESS);
  store.delete(REFRESH);
}

export async function readSession() {
  const store = await cookies();
  return { accessToken: store.get(ACCESS)?.value, refreshToken: store.get(REFRESH)?.value };
}

/** The company is paused. The API's message says so. */
export class PausedError extends Error {}

/**
 * Swaps the refresh token for a new pair and returns the new access token.
 * Requests made at the same moment may all do this: the API accepts repeats for 30 seconds.
 */
export async function renewSession(refreshToken: string): Promise<string | null> {
  const response = await callBackend("/auth/refresh", {
    method: "POST",
    body: JSON.stringify({ refreshToken }),
  });

  if (response.status === 401) {
    await clearSession();
    return null;
  }
  if (response.status === 403) {
    await clearSession();
    throw new PausedError((await response.json()).detail);
  }
  if (!response.ok) {
    throw new Error(`Refresh failed with ${response.status}`);
  }

  const tokens: Tokens = await response.json();
  await saveSession(tokens);
  return tokens.accessToken;
}
