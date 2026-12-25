import { expect, type Locator, type Page } from "@playwright/test";

/** People from the demo data. Every PIN is 1234. */
export const people = {
  admin: "9822055500",
  manager: "9822055510",
  office: "9822055520",
  ravi: "9822055540",
  /** Runs Beatbook, and sees all companies. */
  nisha: "9822077700",
};

export async function signInAs(page: Page, person: keyof typeof people) {
  const response = await call(page, "/session", "POST", { phone: people[person], pin: "1234" });
  expect(response.ok()).toBe(true);
}

/** Calls the web app's own API with the page's cookies, the way its scripts do. */
export function call(page: Page, path: string, method: string, data?: unknown) {
  const origin = new URL(process.env.BASE_URL ?? "http://localhost:3000").origin;
  return page.request.fetch(`/api${path}`, { method, data, headers: { origin } });
}

/** Tests run side by side against one database, so each makes its own lead. */
export async function addLead(page: Page, name: string) {
  const reps: { id: string; name: string }[] = await (await call(page, "/reps", "GET")).json();
  const ravi = reps.find((rep) => rep.name === "Ravi Patil")!;
  const unique = `${name} ${Math.random().toString(36).slice(2, 8)}`;
  const response = await call(page, "/leads", "POST", { name: unique, valueRupees: 12000, ownerId: ravi.id });
  expect(response.status()).toBe(201);
  return (await response.json()) as { id: string; name: string; version: number };
}

export const column = (page: Page, name: string) => page.getByRole("region", { name, exact: true });

export const card = (scope: Page | Locator, name: string) => scope.getByRole("article").filter({ hasText: name });

export async function drag(page: Page, from: Locator, to: Locator) {
  await from.scrollIntoViewIfNeeded();
  const start = (await from.boundingBox())!;
  const end = (await to.boundingBox())!;
  await page.mouse.move(start.x + start.width / 2, start.y + 20);
  await page.mouse.down();
  await page.mouse.move(start.x + start.width / 2 + 20, start.y + 30, { steps: 4 });
  await page.mouse.move(end.x + end.width / 2, Math.max(end.y, 0) + 90, { steps: 12 });
  await page.mouse.up();
}
