import { expect, test } from "@playwright/test";
import { call, signInAs } from "./helpers";

test("whoever runs Beatbook lands on the numbers of all companies", async ({ page }) => {
  await signInAs(page, "nisha");
  await page.goto("/");
  await expect(page).toHaveURL(/\/platform$/);
  await expect(page.getByRole("heading", { level: 1, name: /^₹[\d,]+ in 30 days$/ })).toBeVisible();

  const companies = page.getByRole("table");
  for (const name of ["Pune West Distributors", "Nashik Traders", "Konkan Foods"]) {
    await expect(companies.getByRole("row", { name: new RegExp(name) })).toContainText("₹");
  }
  await expect(page.getByText("Sharma Kirana")).toHaveCount(0);

  await page.getByRole("button", { name: "90 days" }).click();
  await expect(page.getByRole("heading", { level: 1, name: /in 90 days$/ })).toBeVisible();
  await expect(page.getByRole("figure", { name: /Value of all orders/ }).getByRole("listitem")).toHaveCount(90);
});

test("the admin of one company does not get to see the others", async ({ page }) => {
  await signInAs(page, "admin");
  await page.goto("/today");
  await expect(page.getByRole("link", { name: "People" })).toBeVisible();
  await expect(page.getByRole("link", { name: "Platform" })).toHaveCount(0);

  await page.goto("/platform");
  await expect(page.getByText("Only whoever runs Beatbook sees this page.")).toBeVisible();
  expect((await call(page, "/platform/report", "GET")).status()).toBe(403);
});
