import "server-only";
import { callBackend } from "./backend";
import { readSession, renewSession } from "./session";

/**
 * Calls the API as the person who is signed in, and renews their access token when it has run out.
 * Null means nobody is signed in any more.
 */
export async function callAsPerson(path: string, init: RequestInit = {}): Promise<Response | null> {
  const { accessToken, refreshToken } = await readSession();
  if (!refreshToken) {
    return null;
  }
  const response = await callBackend(path, init, accessToken);
  if (response.status !== 401) {
    return response;
  }
  const renewed = await renewSession(refreshToken);
  return renewed ? callBackend(path, init, renewed) : null;
}
