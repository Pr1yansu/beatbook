import { expect, request, type Locator, type Page } from "@playwright/test";

/** Every PIN is 1234. */
export const people = {
  // The demo company, from the demo data.
  admin: "9822055500",
  manager: "9822055510",
  office: "9822055520",
  ravi: "9822055540",
  // Companies of their own, made by companies.setup.ts. The owner is the one who runs Beatbook.
  owner: "9711155500",
  trader: "9711155510",
  lead: "9711155520",
  clerk: "9711155530",
};

export async function signInAs(page: Page, person: keyof typeof people) {
  expect((await tryToSignIn(page, person)).ok()).toBe(true);
}

export const tryToSignIn = (page: Page, person: keyof typeof people) =>
  call(page, "/session", "POST", { phone: people[person], pin: "1234" });

export const unique = (name: string) => `${name} ${Math.random().toString(36).slice(2, 8)}`;

export const newNumber = () => `97${Math.floor(Math.random() * 1e8).toString().padStart(8, "0")}`;

export async function comeWithGoogle(page: Page, account: string) {
  await page.getByRole("link", { name: "Google" }).click();
  await page.getByLabel("Account").fill(account);
  await page.getByRole("button", { name: "Agree" }).click();
}

type Registration = { company: string; name: string; phone: string };

export async function fillRegistration(page: Page, { company, name, phone }: Registration) {
  await page.getByLabel("Company").fill(company);
  await page.getByLabel("Your name").fill(name);
  await page.getByLabel("Mobile number").fill(phone);
  await page.getByLabel("Choose a PIN").fill("1234");
  await page.getByRole("button", { name: "Register" }).click();
}

/** Registers a company and approves it, without looking at the pages. @param page where the owner is signed in */
export async function openCompany(page: Page, registration: Registration) {
  const visitor = await request.newContext();
  const origin = new URL(process.env.BASE_URL ?? "http://localhost:3000").origin;
  const asked = await visitor.post(`${origin}/api/session/register`, {
    data: { ...registration, pin: "1234" },
    headers: { origin },
  });
  expect(asked.ok()).toBe(true);
  await visitor.dispose();

  const requests: { id: string; company: string }[] = await (await call(page, "/platform/requests", "GET")).json();
  const id = requests.find((one) => one.company === registration.company)!.id;
  expect((await call(page, `/platform/requests/${id}/approve`, "POST")).ok()).toBe(true);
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
  const response = await call(page, "/leads", "POST", { name: unique(name), valueRupees: 12000, ownerId: ravi.id });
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
