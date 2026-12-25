import { expect, test, type Page } from "@playwright/test";
import { call, people, signInAs } from "./helpers";

/** A new account each time, because tests share the database. */
const newAccount = () => `${Math.random().toString(36).slice(2, 10)}@example.com`;

async function agreeAs(page: Page, account: string) {
  await page.getByLabel("Account").fill(account);
  await page.getByRole("button", { name: "Agree" }).click();
}

test("an account is connected with the PIN once, and is enough after that", async ({ page }) => {
  const account = newAccount();
  await page.goto("/login");
  await page.getByRole("link", { name: "Google" }).click();
  await agreeAs(page, account);

  await expect(page.getByRole("status")).toContainText(`connect ${account} (Google)`);
  await page.getByLabel("Mobile number").fill(people.office);
  await page.getByLabel("PIN").fill("1234");
  await page.getByRole("button", { name: "Sign in" }).click();
  await expect(page.getByRole("button", { name: "Sign out" })).toBeVisible();

  await page.getByRole("button", { name: "Sign out" }).click();
  await expect(page).toHaveURL("/login");
  await page.getByRole("link", { name: "Google" }).click();
  await agreeAs(page, account);
  await expect(page.getByRole("link", { name: "Vikram" })).toBeVisible();
});

test("somebody who is still signed in with their PIN is not asked for it again", async ({ page }) => {
  const account = newAccount();
  // The page was left open, and they signed in in another tab since.
  await page.goto("/login");
  await expect(page.getByRole("link", { name: "Google" })).toBeVisible();
  await signInAs(page, "manager");
  await page.getByRole("link", { name: "Google" }).click();
  await agreeAs(page, account);
  await expect(page).toHaveURL("/account?connected=google");
  await expect(page.getByRole("status")).toContainText(`${account} now belongs to`);

  await page.getByRole("button", { name: "Sign out" }).click();
  await page.getByRole("link", { name: "Google" }).click();
  await agreeAs(page, account);
  await expect(page.getByRole("button", { name: "Sign out" })).toBeVisible();
});

test("somebody who used their PIN here before only types the PIN", async ({ page }) => {
  await signInAs(page, "office");
  await call(page, "/session", "DELETE");
  await page.goto("/login");
  await expect(page.getByLabel("Mobile number")).toHaveValue("");
  await page.getByRole("link", { name: "GitHub" }).click();
  await agreeAs(page, newAccount());

  await expect(page.getByLabel("Mobile number")).toHaveValue(people.office);
  await expect(page.getByLabel("PIN")).toBeFocused();
  await page.keyboard.type("1234");
  await page.keyboard.press("Enter");
  await expect(page.getByRole("button", { name: "Sign out" })).toBeVisible();
});

test("an account that belongs to somebody else at this computer is not connected", async ({ page }) => {
  await page.goto("/login");
  await page.getByRole("link", { name: "GitHub" }).click();
  await agreeAs(page, newAccount());

  await page.getByRole("button", { name: "Don't connect it" }).click();
  await expect(page.getByRole("status")).toHaveCount(0);
  await expect(page.getByRole("link", { name: "GitHub" })).toBeVisible();
});

test("accounts are connected and disconnected on the account page", async ({ page }) => {
  await page.setViewportSize({ width: 375, height: 812 });
  const account = `somebody.with.a.rather.long.name.${newAccount()}`;
  await signInAs(page, "admin");
  await page.goto("/account");
  await page.getByRole("link", { name: "Connect Facebook" }).click();
  await agreeAs(page, account);

  await expect(page).toHaveURL("/account");
  await expect(page.getByText(account)).toBeVisible();
  const overflow = await page.evaluate(() => document.documentElement.scrollWidth - window.innerWidth);
  expect(overflow).toBeLessThanOrEqual(0);
  await page.getByRole("button", { name: "Disconnect Facebook" }).click();
  await expect(page.getByText(account)).toHaveCount(0);
});

test("cancelling at the provider is explained", async ({ page }) => {
  await page.goto("/login");
  await page.getByRole("link", { name: "Facebook" }).click();
  await page.getByRole("button", { name: "Cancel" }).click();

  await expect(page.getByRole("alert").filter({ hasText: "You did not finish signing in there" })).toBeVisible();
  await expect(page.getByLabel("PIN")).toBeVisible();
});

test("a result from another browser signs nobody in", async ({ page }) => {
  await page.goto("/api/session/social/done?result=stolen");

  await expect(page).toHaveURL("/login?problem=failed");
});
