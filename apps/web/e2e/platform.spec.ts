import { expect, test } from "@playwright/test";
import { call, newNumber, openCompany, signInAs, unique } from "./helpers";

test("whoever runs Beatbook lands on the numbers of all companies", async ({ page }) => {
  await signInAs(page, "owner");
  await page.goto("/");
  await expect(page).toHaveURL(/\/platform$/);
  await expect(page.getByRole("heading", { level: 1, name: /^₹[\d,]+ in 30 days$/ })).toBeVisible();

  const companies = page.getByRole("table");
  await expect(companies.getByRole("row", { name: /Nagar Traders/ })).toContainText("₹");
  await expect(companies.getByText("Pune West Distributors")).toHaveCount(0);

  await page.getByRole("button", { name: "90 days" }).click();
  await expect(page.getByRole("heading", { level: 1, name: /in 90 days$/ })).toBeVisible();
  await expect(page.getByRole("figure", { name: /Value of all orders/ }).getByRole("listitem")).toHaveCount(90);
});

test("the admin of one company does not get to see the others", async ({ page }) => {
  await signInAs(page, "admin");
  await page.goto("/today");
  await expect(page.getByRole("link", { name: "People" })).toBeVisible();
  await expect(page.getByRole("link", { name: "Companies" })).toHaveCount(0);

  for (const path of ["/platform", "/companies"]) {
    await page.goto(path);
    await expect(page.getByText("Only whoever runs Beatbook sees this page.")).toBeVisible();
  }
  expect((await call(page, "/platform/report", "GET")).status()).toBe(403);
});

test("a paused company is told so, and carries on once it is opened again", async ({ page, browser }) => {
  await signInAs(page, "owner");
  const company = unique("Satara Agencies");
  const phone = newNumber();
  await openCompany(page, { company, name: "Asha Kadam", phone });

  const visitor = await (await browser.newContext()).newPage();
  const signIn = async () => {
    await visitor.getByLabel("Mobile number").fill(phone);
    await visitor.getByLabel("PIN").fill("1234");
    await visitor.getByRole("button", { name: "Sign in" }).click();
  };
  await visitor.goto("/login");
  await signIn();
  await expect(visitor.getByRole("banner")).toContainText(company);

  await page.goto("/companies");
  const row = page.getByRole("listitem").filter({ hasText: company });
  await expect(row).toContainText("Active");
  await row.getByRole("button", { name: `Pause ${company}` }).click();
  await page.getByRole("dialog").getByRole("button", { name: "Pause" }).click();
  await expect(row).toContainText("Paused");

  // Their next page needs a new token, and doesn't get one.
  await visitor.context().clearCookies({ name: "beatbook_access" });
  await visitor.reload();
  await expect(visitor).toHaveURL(/\/login$/);
  await signIn();
  await expect(visitor.getByRole("alert").filter({ hasText: "is paused" })).toBeVisible();

  await row.getByRole("button", { name: `Open again ${company}` }).click();
  await expect(row).toContainText("Active");
  await signIn();
  await expect(visitor.getByRole("banner")).toContainText(company);
});

test("an admin renames their company", async ({ page }) => {
  await signInAs(page, "owner");
  const company = unique("Karad Foods");
  const phone = newNumber();
  await openCompany(page, { company, name: "Asha Kadam", phone });
  await call(page, "/session", "POST", { phone, pin: "1234" });

  await page.goto("/people");
  await page.getByRole("button", { name: "Rename company" }).click();
  await page.getByRole("dialog").getByLabel("Company").fill(`${company} and Sons`);
  await page.getByRole("dialog").getByRole("button", { name: "Save" }).click();
  await expect(page.getByRole("banner")).toContainText(`${company} and Sons`);
});
