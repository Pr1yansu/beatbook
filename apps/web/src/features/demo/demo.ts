import { type Role, type User } from "@/features/session/session";
import { api, ApiError } from "@/lib/api";

/** The rep's side is an app of its own, so it is not among them. */
export const demoRoles: Role[] = ["ADMIN", "MANAGER", "OFFICE"];

/** Each try waits up to 45 seconds, and a sleeping server is awake after about one minute. */
const TRIES = 4;

/** Signs in as somebody of the demo company, for as long as the server needs to wake up. */
export async function openDemo(role: Role): Promise<User> {
  for (let left = TRIES - 1; ; left--) {
    try {
      return await api<User>("/session/demo", "POST", { role });
    } catch (error) {
      if (left === 0 || !(error instanceof ApiError && error.status === 503)) throw error;
      await new Promise((resolve) => setTimeout(resolve, 3000));
    }
  }
}
