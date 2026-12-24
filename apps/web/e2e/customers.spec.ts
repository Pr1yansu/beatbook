import { expect, test } from "@playwright/test";
import { call, signInAs } from "./helpers";

test("adding a customer and finding it again", async ({ page }) => {
  await signInAs(page, "office");
  await page.goto("/customers");
  const name = `Ganesh Stores ${Date.now()}`;

  await page.getByRole("button", { name: "Add customer" }).click();
  await page.getByLabel("Shop name").fill(name);
  await page.getByLabel("Phone").fill("+91 98220 77777");
  await page.getByRole("button", { name: "Save customer" }).click();

  await expect(page.getByRole("heading", { name })).toBeVisible();
  await expect(page.getByText("98220 77777")).toBeVisible();

  await page.getByRole("link", { name: "All customers" }).click();
  await page.getByPlaceholder("Search by shop name").fill(name);
  await expect(page.getByRole("heading", { name: "1 customer" })).toBeVisible();
});

test("the second person to save sees the first one's change", async ({ page }) => {
  await signInAs(page, "office");
  const created = await (await call(page, "/customers", "POST", { name: `Shared ${Date.now()}` })).json();
  await page.goto(`/customers/${created.id}`);
  await page.getByLabel("Phone").fill("98220 55573");

  await call(page, `/customers/${created.id}`, "PUT", { ...created, phone: "9822055514" });
  await page.getByRole("button", { name: "Save customer" }).click();
  await expect(page.getByText("Someone else changed this just now")).toBeVisible();

  await page.getByRole("button", { name: "Show the latest" }).click();
  await expect(page.getByLabel("Phone")).toHaveValue("9822055514");

  await page.getByLabel("Phone").fill("98220 55573");
  await page.getByRole("button", { name: "Save customer" }).click();
  await expect(page.getByText("Saved.")).toBeVisible();
});
