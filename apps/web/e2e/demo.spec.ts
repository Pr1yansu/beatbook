import AxeBuilder from "@axe-core/playwright";
import { expect, test } from "@playwright/test";
import { call, signInAs } from "./helpers";

test("a visitor opens the demo from the first page and looks at it as three people", async ({ page }) => {
  await page.goto("/");
  await expect(page.getByRole("heading", { level: 1 })).toHaveText("Field sales that works without signal");
  await page.getByRole("link", { name: "Try the demo" }).click();
  await expect(page).toHaveURL(/\/today$/);

  const demo = page.getByRole("region", { name: "Demo" });
  await expect(demo.getByRole("button", { name: "Admin" })).toHaveAttribute("aria-pressed", "true");
  await expect(page.getByRole("link", { name: "People" })).toBeVisible();

  await demo.getByRole("button", { name: "Office" }).click();
  await expect(page).toHaveURL(/\/orders$/);
  await expect(demo.getByRole("button", { name: "Office" })).toHaveAttribute("aria-pressed", "true");
  await expect(page.getByRole("link", { name: "People" })).toHaveCount(0);

  await demo.getByRole("button", { name: "Register your company" }).click();
  await expect(page).toHaveURL(/\/register$/);
  await expect(page.getByLabel("Company")).toBeVisible();
});

test("the shared link asks somebody who is signed in first", async ({ page }) => {
  await signInAs(page, "clerk");
  await page.goto("/demo");
  await expect(page.getByRole("heading", { name: "Open the demo?" })).toBeVisible();
  expect((await new AxeBuilder({ page }).analyze()).violations).toEqual([]);

  await page.getByRole("link", { name: "Stay where I am" }).click();
  await expect(page.getByRole("link", { name: "Omkar" })).toBeVisible();

  await page.goto("/demo");
  await page.getByRole("button", { name: "Open the demo" }).click();
  await expect(page.getByRole("region", { name: "Demo" })).toBeVisible();
});

test("the demo waits for a server that is still waking up", async ({ page }) => {
  let asked = 0;
  await page.route("**/api/session/demo", (route) =>
    ++asked < 3 ? route.fulfill({ status: 503, json: { detail: "The server can't be reached" } }) : route.continue(),
  );
  await page.goto("/demo");

  await expect(page.getByRole("status")).toContainText("The server was asleep");
  await expect(page).toHaveURL(/\/today$/, { timeout: 15_000 });
  expect(asked).toBe(3);
});

test("visitors can't change who works in the demo", async ({ page }) => {
  await signInAs(page, "admin");
  await page.goto("/people");
  await expect(page.getByText("Everybody shares this demo")).toBeVisible();
  await expect(page.getByRole("button", { name: /Add person|Rename company|Switch off/ })).toHaveCount(0);

  expect((await call(page, "/company", "PUT", { name: "Mine" })).status()).toBe(403);
});
