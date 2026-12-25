import AxeBuilder from "@axe-core/playwright";
import { expect, test } from "@playwright/test";
import { card, signInAs } from "./helpers";

const pages = {
  manager: [
    "/today",
    "/sales",
    "/orders",
    "/pipeline",
    "/customers",
    "/customers/c0000000-0000-0000-0000-000000000001",
    "/routes",
    "/conflicts",
    "/account",
  ],
  admin: ["/products", "/people", "/chaos"],
  owner: ["/platform", "/companies", "/requests"],
};
const visits = [
  ...["/", "/login", "/register", "/register/waiting"].map((path) => ({ path, person: undefined })),
  ...pages.manager.map((path) => ({ path, person: "manager" as const })),
  ...pages.admin.map((path) => ({ path, person: "admin" as const })),
  ...pages.owner.map((path) => ({ path, person: "owner" as const })),
];

for (const { path, person } of visits) {
  test(`${path} is accessible and fits a phone`, async ({ page }) => {
    if (person) {
      await signInAs(page, person);
    }
    await page.goto(path);
    await expect(page.getByRole("heading", { level: 1 })).toBeVisible();
    await expect(page.getByText("Loading…")).toHaveCount(0);
    expect((await new AxeBuilder({ page }).analyze()).violations).toEqual([]);

    await page.setViewportSize({ width: 375, height: 812 });
    const overflow = await page.evaluate(() => document.documentElement.scrollWidth - window.innerWidth);
    expect(overflow).toBeLessThanOrEqual(0);
  });
}

test("an opened lead is accessible and closes with Escape", async ({ page }) => {
  await signInAs(page, "manager");
  await page.goto("/pipeline");
  await card(page, "Hotel Swad").getByRole("button").press("Enter");
  await expect(page.getByRole("dialog")).toContainText("Added by Ravi Patil");
  expect((await new AxeBuilder({ page }).analyze()).violations).toEqual([]);

  await page.keyboard.press("Escape");
  await expect(page.getByRole("dialog")).toHaveCount(0);
});
