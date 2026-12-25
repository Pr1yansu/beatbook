import AxeBuilder from "@axe-core/playwright";
import { expect, test, type Page } from "@playwright/test";

// One after the other, because the first one makes the owner.
test.describe.configure({ mode: "default" });

const unique = (name: string) => `${name} ${Math.random().toString(36).slice(2, 8)}`;
const newNumber = () => `97${Math.floor(Math.random() * 1e8).toString().padStart(8, "0")}`;

async function comeWithGoogle(page: Page, account: string) {
  await page.getByRole("link", { name: "Google" }).click();
  await page.getByLabel("Account").fill(account);
  await page.getByRole("button", { name: "Agree" }).click();
}

async function register(page: Page, company: string, person: string, phone: string) {
  await page.getByLabel("Company").fill(company);
  await page.getByLabel("Your name").fill(person);
  await page.getByLabel("Mobile number").fill(phone);
  await page.getByLabel("Choose a PIN").fill("4821");
  await page.getByRole("button", { name: "Register" }).click();
}

/** Registers the owner's own company the first time. After that Google is enough. */
async function signInAsOwner(page: Page) {
  await page.goto("/register");
  await comeWithGoogle(page, "owner@beatbook.test");
  await expect(page.getByRole("button", { name: /Register|Sign out/ })).toBeVisible();
  if (page.url().endsWith("/register")) {
    await expect(page.getByRole("status")).toContainText("You register with owner@beatbook.test (Google)");
    await register(page, "Beatbook HQ", "Priya Nair", newNumber());
  }
  await expect(page).toHaveURL(/\/platform$/);
}

test("a company registers, the owner gets a mail and approves it, and it can sign in", async ({ page, browser }) => {
  await signInAsOwner(page);
  const company = unique("Satara Agencies");
  const visitor = await (await browser.newContext()).newPage();
  await visitor.goto("/login");
  await visitor.getByRole("link", { name: "Register it" }).click();
  await register(visitor, company, "Asha Kadam", newNumber());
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
  await visitor.getByLabel("PIN").fill("4821");
  await visitor.getByRole("button", { name: "Sign in" }).click();
  await expect(visitor).toHaveURL(/\/today$/);
  await expect(visitor.getByRole("link", { name: "People" })).toBeVisible();
  await expect(visitor.getByRole("link", { name: "Requests" })).toHaveCount(0);
});

test("a company that registers with Google finds its request again, and hears a no", async ({ page, browser }) => {
  await signInAsOwner(page);
  const company = unique("Karad Foods");
  const account = `${unique("asha").replace(" ", ".")}@example.com`;
  const first = await (await browser.newContext()).newPage();
  await first.goto("/register");
  await comeWithGoogle(first, account);
  await register(first, company, "Asha Kadam", newNumber());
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
  await register(page, "Satara Agencies", "Asha Kadam", "12345");

  await expect(page.getByText("Enter a 10-digit mobile number")).toBeVisible();
  await expect(page.getByLabel("Company")).toHaveValue("Satara Agencies");
});
