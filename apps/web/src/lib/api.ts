export class ApiError extends Error {
  constructor(
    readonly status: number,
    message: string,
    /** Problems with single form fields, by field name. */
    readonly fields: Record<string, string> = {},
  ) {
    super(message);
  }
}

export async function api<T>(path: string, method = "GET", body?: unknown): Promise<T> {
  let response: Response;
  try {
    response = await fetch(`/api${path}`, { method, body: body === undefined ? undefined : JSON.stringify(body) });
  } catch {
    throw new ApiError(0, "You seem to be offline. Check your connection and try again.");
  }

  if (response.status === 401 && path !== "/session") {
    // eslint-disable-next-line @next/next/no-location-assign-relative-destination -- clears all state
    window.location.assign("/login");
  }
  if (!response.ok) {
    const problem = await response.json().catch(() => ({}));
    throw new ApiError(response.status, problem.detail ?? "Something went wrong. Try again.", problem.fields);
  }
  return response.status === 204 ? (undefined as T) : response.json();
}

export function isConflict(error: unknown) {
  return error instanceof ApiError && error.status === 409;
}

export function fieldErrors(error: unknown) {
  return error instanceof ApiError ? error.fields : {};
}
