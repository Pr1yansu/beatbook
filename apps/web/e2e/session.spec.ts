import { expect, test } from "@playwright/test";
import { call, people, signInAs } from "./helpers";

test("signing in and out", async ({ page }) => {
  await page.goto("/pipeline");
  await expect(page).toHaveURL("/login");

  await page.getByLabel("Mobile number").fill(people.manager);
  await page.getByLabel("PIN").fill("1234");
  await page.getByRole("button", { name: "Sign in" }).click();
  await expect(page).toHaveURL("/today");

  await page.getByRole("button", { name: "Sign out" }).click();
  await expect(page).toHaveURL("/login");
  await page.goto("/customers");
  await expect(page).toHaveURL("/login");
});

test("a wrong PIN is explained", async ({ page }) => {
  await page.goto("/login");
  await page.getByLabel("Mobile number").fill(people.admin);
  await page.getByLabel("PIN").fill("9999");
  await page.getByRole("button", { name: "Sign in" }).click();

  await expect(page.getByRole("alert").filter({ hasText: "Could not sign you in" })).toBeVisible();
});

test("page scripts cannot read the login tokens", async ({ page, context }) => {
  await signInAs(page, "manager");
  await page.goto("/pipeline");
  await expect(page.getByRole("heading", { name: /in open leads/ })).toBeVisible();

  expect(await page.evaluate(() => document.cookie)).not.toContain("beatbook");
  const cookies = (await context.cookies()).filter((cookie) => cookie.name.startsWith("beatbook_"));
  // The two tokens, and the number of whoever used their PIN here last.
  expect(cookies).toHaveLength(3);
  expect(cookies.every((cookie) => cookie.httpOnly && cookie.secure && cookie.sameSite === "Lax")).toBe(true);
});

test("an expired access token is renewed without signing out", async ({ page, context }) => {
  await signInAs(page, "manager");
  const before = (await context.cookies()).find((cookie) => cookie.name === "beatbook_refresh")!.value;
  await context.clearCookies({ name: "beatbook_access" });

  // The page asks for several things at once, and each request finds the token missing.
  await page.goto("/pipeline");

  await expect(page.getByRole("heading", { name: /in open leads/ })).toBeVisible();
  const after = (await context.cookies()).find((cookie) => cookie.name === "beatbook_refresh")!.value;
  expect(after).not.toBe(before);
});

test("other websites and private API paths are refused", async ({ page }) => {
  await signInAs(page, "manager");

  const crossSite = await page.request.post("/api/customers", {
    data: { name: "Planted" },
    headers: { origin: "https://example.com" },
  });
  expect(crossSite.status()).toBe(403);
  expect((await call(page, "/auth/login", "POST", {})).status()).toBe(404);
  expect((await call(page, "/leads/%2e%2e%2factuator", "GET")).status()).toBeGreaterThanOrEqual(400);
});
