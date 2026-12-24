import { expect, test } from "@playwright/test";
import { addLead, call, card, column, drag, signInAs } from "./helpers";

test("dragging a lead moves it for good", async ({ page }) => {
  await signInAs(page, "manager");
  const lead = await addLead(page, "Drag me");
  await page.goto("/pipeline");

  const saved = page.waitForResponse((response) => response.url().endsWith(`/leads/${lead.id}/stage`));
  await drag(page, card(page, lead.name), column(page, "Contacted"));
  await expect(card(column(page, "Contacted"), lead.name)).toBeVisible();
  expect((await saved).status()).toBe(200);

  await page.reload();
  await expect(card(column(page, "Contacted"), lead.name)).toBeVisible();
});

test("a new lead cannot be dragged straight to won", async ({ page }) => {
  await signInAs(page, "manager");
  const lead = await addLead(page, "Too soon");
  await page.goto("/pipeline");

  await drag(page, card(page, lead.name), column(page, "Won"));

  await expect(card(column(page, "New"), lead.name)).toBeVisible();
  await expect(page.getByRole("dialog")).toHaveCount(0);
});

test("winning a lead asks first, then adds the customer", async ({ page }) => {
  await signInAs(page, "manager");
  const lead = await addLead(page, "Winner");
  await call(page, `/leads/${lead.id}/stage`, "PUT", { stage: "QUOTED", version: lead.version });
  await page.goto("/pipeline");

  await card(page, lead.name).getByRole("button").click();
  await page.getByRole("dialog").getByRole("button", { name: "Won", exact: true }).click();
  await page.getByRole("button", { name: "Mark as won" }).click();
  await expect(card(column(page, "Won"), lead.name)).toBeVisible();

  await page.getByRole("link", { name: "Customers" }).click();
  await page.getByPlaceholder("Search by shop name").fill(lead.name);
  await expect(page.getByRole("link", { name: lead.name })).toBeVisible();
});

test("a card goes back when someone else moved it first", async ({ page, browser }) => {
  await signInAs(page, "manager");
  const lead = await addLead(page, "Contested");
  await page.goto("/pipeline");
  await expect(card(column(page, "New"), lead.name)).toBeVisible();

  const rep = await browser.newPage();
  await signInAs(rep, "ravi");
  const moved = await call(rep, `/leads/${lead.id}/stage`, "PUT", { stage: "QUOTED", version: lead.version });
  expect(moved.ok()).toBe(true);
  await rep.close();

  await drag(page, card(page, lead.name), column(page, "Contacted"));

  await expect(page.getByText("Someone else changed this just now")).toBeVisible();
  await expect(card(column(page, "Quoted"), lead.name)).toBeVisible();
});

test("adding, editing and losing a lead", async ({ page }) => {
  await signInAs(page, "manager");
  await page.goto("/pipeline");
  const name = `Form lead ${Date.now()}`;

  await page.getByRole("button", { name: "Add lead" }).click();
  await page.getByLabel("Shop name").fill(name);
  await page.getByLabel("Phone (optional)").fill("12345");
  await page.getByLabel("Expected value in rupees").fill("45000");
  await page.getByLabel("Rep", { exact: true }).selectOption({ label: "Kiran Jadhav, Wakad" });
  await page.getByRole("button", { name: "Save lead" }).click();
  await expect(page.getByText("Enter a 10-digit mobile number")).toBeVisible();

  await page.getByLabel("Phone (optional)").fill("98220 12345");
  await page.getByRole("button", { name: "Save lead" }).click();
  await expect(card(column(page, "New"), name)).toContainText("₹45,000");

  await card(page, name).getByRole("button").click();
  await page.getByRole("button", { name: "Edit lead" }).click();
  await page.getByLabel("Expected value in rupees").fill("50000");
  await page.getByRole("button", { name: "Save lead" }).click();
  await expect(page.getByRole("dialog")).toContainText("₹50,000");

  await page.getByRole("dialog").getByRole("button", { name: "Lost" }).click();
  await expect(page.getByText(`${name} is marked lost.`)).toBeVisible();
  await expect(card(page, name)).toHaveCount(0);

  await page.getByRole("button", { name: "Move to Contacted" }).click();
  await expect(card(column(page, "Contacted"), name)).toBeVisible();
});

test("each role gets its own view", async ({ page }) => {
  await signInAs(page, "admin");
  await page.goto("/");
  await expect(page).toHaveURL("/today");
  await page.goto("/pipeline");
  await expect(card(page, "Shree Mart")).toBeVisible();
  await expect(page.getByRole("button", { name: "Add lead" })).toHaveCount(0);

  await signInAs(page, "office");
  await page.goto("/");
  await expect(page).toHaveURL("/orders");
  await expect(page.getByRole("link", { name: "Pipeline" })).toHaveCount(0);

  await signInAs(page, "ravi");
  await page.goto("/pipeline");
  await expect(card(page, "Shree Mart")).toBeVisible();
  await expect(card(page, "Baner Bites")).toHaveCount(0);
});
