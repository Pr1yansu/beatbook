import AxeBuilder from "@axe-core/playwright";
import { expect, test } from "@playwright/test";
import { comeWithGoogle, fillRegistration, newNumber, signInAs, unique } from "./helpers";

test("a company registers, the owner gets a mail and approves it, and it can sign in", async ({ page, browser }) => {
  await page.goto("/login");
  await comeWithGoogle(page, "owner@beatbook.test");
  await expect(page).toHaveURL(/\/platform$/);
  const company = unique("Satara Agencies");
  const visitor = await (await browser.newContext()).newPage();
  await visitor.goto("/login");
  await visitor.getByRole("link", { name: "Register it" }).click();
  await fillRegistration(visitor, { company, name: "Asha Kadam", phone: newNumber() });
  await expect(visitor.getByRole("heading", { name: `${company} is waiting for approval` })).toBeVisible();

  await expect(async () => {
    const mails: { subject: string }[] = await (await fetch(`${process.env.PRETEND_URL}/emails`)).json();
    expect(mails.map((mail) => mail.subject)).toContain(`${company} wants to join Beatbook`);
  }).toPass({ timeout: 10_000 });

  await page.goto("/requests");
  await expect(page.getByRole("button", { name: `Approve ${company}` })).toBeVisible();
  expect((await new AxeBuilder({ page }).analyze()).violations).toEqual([]);
  await page.getByRole("button", { name: `Approve ${company}` }).click();
  await expect(page.getByRole("status")).toContainText(`${company} can sign in now`);
  await expect(page.getByRole("link", { name: "Tell Asha Kadam on WhatsApp" })).toHaveAttribute("href", /^https:\/\/wa\.me\/9197/);

  // Their page asks by itself, and already knows the number.
  await expect(visitor.getByRole("heading", { name: `${company} is approved` })).toBeVisible({ timeout: 25_000 });
  await visitor.getByLabel("PIN").fill("1234");
  await visitor.getByRole("button", { name: "Sign in" }).click();
  await expect(visitor).toHaveURL(/\/today$/);
  await expect(visitor.getByRole("link", { name: "People" })).toBeVisible();
  await expect(visitor.getByRole("link", { name: "Requests" })).toHaveCount(0);
});

test("a company that registers with Google finds its request again, and hears a no", async ({ page, browser }) => {
  await signInAs(page, "owner");
  const company = unique("Karad Foods");
  const account = `${unique("asha").replace(" ", ".")}@example.com`;
  const first = await (await browser.newContext()).newPage();
  await first.goto("/register");
  await comeWithGoogle(first, account);
  await fillRegistration(first, { company, name: "Asha Kadam", phone: newNumber() });
  await expect(first.getByRole("heading", { name: `${company} is waiting` })).toBeVisible();

  const second = await (await browser.newContext()).newPage();
  await second.goto("/login");
  await comeWithGoogle(second, account);
  await expect(second.getByRole("heading", { name: `${company} is waiting` })).toBeVisible();

  await page.goto("/requests");
  await expect(page.getByRole("listitem").filter({ hasText: company })).toContainText(account);
  await page.getByRole("button", { name: `Decline ${company}` }).click();
  await page.getByRole("dialog").getByRole("button", { name: "Decline" }).click();
  await expect(page.getByRole("button", { name: `Decline ${company}` })).toHaveCount(0);

  await second.reload();
  await expect(second.getByRole("heading", { name: `${company} was not approved` })).toBeVisible();
  await expect(second.getByRole("link", { name: "Register again" })).toBeVisible();
});

test("the form says what is wrong and keeps what was typed", async ({ page }) => {
  await page.goto("/register");
  await fillRegistration(page, { company: "Satara Agencies", name: "Asha Kadam", phone: "12345" });

  await expect(page.getByText("Enter a 10-digit mobile number")).toBeVisible();
  await expect(page.getByLabel("Company")).toHaveValue("Satara Agencies");
});
