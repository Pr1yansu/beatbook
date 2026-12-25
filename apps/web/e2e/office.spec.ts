import AxeBuilder from "@axe-core/playwright";
import { expect, test } from "@playwright/test";
import { call, signInAs } from "./helpers";
import { randomUUID } from "node:crypto";

const sharma = "c0000000-0000-0000-0000-000000000001";
const sunflowerOil = "e0000000-0000-0000-0000-000000000001";

test("a rep's order is confirmed, and the shop hears about it", async ({ page }) => {
  const order = randomUUID();
  await signInAs(page, "ravi");
  const placed = await call(page, `/orders/${order}`, "PUT", {
    customerId: sharma,
    placedAt: new Date().toISOString(),
    lines: [{ productId: sunflowerOil, quantity: 7 }],
  });
  expect(placed.status()).toBeLessThan(300);

  await signInAs(page, "office");
  await page.goto("/orders");
  await page.getByRole("button", { name: /^Notifications, / }).click();
  const news = page.getByRole("dialog", { name: "Notifications" });
  await expect(news.getByRole("link", { name: /New order from Sharma Kirana Store.*₹994/ }).first()).toBeVisible();
  expect((await new AxeBuilder({ page }).analyze()).violations).toEqual([]);
  await news.getByRole("button", { name: "Close" }).click();
  // Other tests keep adding orders, so the bell itself may already count a newer one.
  await expect(async () => {
    await page.getByRole("button", { name: /^Notifications/ }).click();
    const text = await news.getByRole("link", { name: /₹994/ }).first().textContent();
    await news.getByRole("button", { name: "Close" }).click();
    expect(text).not.toContain("(new)");
  }).toPass();

  await page.getByRole("button", { name: /Sharma Kirana Store/ }).filter({ hasText: "₹994" }).first().click();
  await page.getByRole("button", { name: "Confirm and tell the shop" }).click();
  await expect(page.getByRole("button", { name: "Mark as packed" })).toBeVisible();

  await page.getByRole("link", { name: "Sharma Kirana Store" }).click();
  const timeline = page.getByRole("region", { name: "Timeline" });
  await expect(timeline.getByText("your order for ₹994 is confirmed").first()).toBeVisible();
  await expect(timeline.getByText("Ok. Please send before 10 am.").first()).toBeVisible({ timeout: 20_000 });

  const reply = `It leaves at 9 (${order.slice(0, 6)})`;
  await page.getByLabel("Reply on WhatsApp").fill(reply);
  await page.getByRole("button", { name: "Send" }).click();
  await expect(timeline.getByText(reply)).toBeVisible();
});

test("the desktop shows an alert for an order that arrives later", async ({ page, context }) => {
  await context.grantPermissions(["notifications"]);
  await page.addInitScript(() => {
    const shown: string[] = [];
    Object.assign(window, { shown });
    window.Notification = class extends EventTarget {
      static permission = "granted";
      constructor(title: string) {
        super();
        shown.push(title);
      }
    } as unknown as typeof Notification;
  });
  await signInAs(page, "admin");
  await page.goto("/products");
  await expect(page.getByRole("button", { name: /^Notifications/ })).toBeVisible();

  const api = process.env.API_URL ?? "http://localhost:8080";
  const login = await page.request.post(`${api}/auth/login`, { data: { phone: "9822055540", pin: "1234" } });
  const { accessToken } = await login.json();
  await page.waitForLoadState("networkidle");
  await page.request.put(`${api}/orders/${randomUUID()}`, {
    headers: { Authorization: `Bearer ${accessToken}` },
    data: { customerId: sharma, placedAt: new Date().toISOString(), lines: [{ productId: sunflowerOil, quantity: 1 }] },
  });

  await expect
    .poll(() => page.evaluate(() => (window as unknown as { shown: string[] }).shown), { timeout: 25_000 })
    .toContain("New order from Sharma Kirana Store");
});

test("a manager settles a conflict", async ({ page }) => {
  await signInAs(page, "office");
  const shop = await (await call(page, "/customers", "POST", { name: `Split ${Date.now()}`, area: "Kothrud" })).json();
  await call(page, `/customers/${shop.id}`, "PUT", { ...shop, area: "Baner" });

  // What a phone sends that last heard "Kothrud". The web app does not offer /sync, so this goes to the API itself.
  const api = process.env.API_URL ?? "http://localhost:8080";
  const login = await page.request.post(`${api}/auth/login`, { data: { phone: "9822055540", pin: "1234" } });
  const { accessToken } = await login.json();
  const pushed = await page.request.post(`${api}/sync/push`, {
    headers: { Authorization: `Bearer ${accessToken}` },
    data: {
      operations: [
        {
          id: randomUUID(),
          type: "EDIT_CUSTOMER",
          recordId: shop.id,
          details: { fields: { area: { from: "Kothrud", to: "Karve Nagar" } } },
        },
      ],
    },
  });
  expect((await pushed.json()).answers[0].status).toBe("NEEDS_OFFICE");

  await signInAs(page, "manager");
  await page.goto("/conflicts");
  const conflict = page.getByRole("article").filter({ hasText: shop.name });
  await expect(conflict).toContainText("Baner");
  await conflict.getByRole("button", { name: "Keep Ravi's version" }).click();
  await expect(conflict).toHaveCount(0);
  expect((await (await call(page, `/customers/${shop.id}`, "GET")).json()).area).toBe("Karve Nagar");
});

test("a manager changes a route", async ({ page }) => {
  await signInAs(page, "manager");
  await page.goto("/routes");
  await page.getByLabel("Rep", { exact: true }).selectOption({ label: "Kiran Jadhav" });
  await page.getByRole("button", { name: "Sun" }).click();
  const shops = page.getByRole("listitem");
  await expect(shops.filter({ hasText: "Wakad Super Shoppe" })).toBeVisible();

  await page.getByRole("button", { name: "Move Wakad Super Shoppe down" }).click();
  await page.getByRole("button", { name: "Save route" }).click();
  await expect(page.getByText("Saved.")).toBeVisible();

  await page.reload();
  await page.getByLabel("Rep", { exact: true }).selectOption({ label: "Kiran Jadhav" });
  await page.getByRole("button", { name: "Sun" }).click();
  await expect(shops.filter({ hasText: "Hinjawadi Needs" })).toContainText("1");
});

test("an admin adds a product, then its price and stock change", async ({ page }) => {
  await signInAs(page, "admin");
  await page.goto("/products");
  const name = `Mustard oil ${Date.now()}`;
  await page.getByRole("button", { name: "Add product" }).click();
  await page.getByLabel("Name").fill(name);
  await page.getByLabel("Pack size").fill("1 L");
  await page.getByLabel("Price in rupees").fill("142.35");
  await page.getByLabel("In stock now").fill("5");
  await page.getByRole("button", { name: "Save" }).click();

  const product = page.getByRole("listitem").filter({ hasText: name });
  await expect(product).toContainText("₹142.35");
  await expect(product).toContainText("5 left");

  await product.getByRole("button", { name: "Price" }).click();
  await page.getByLabel("Price in rupees").fill("150");
  await page.getByRole("button", { name: "Save" }).click();
  await expect(product).toContainText("₹150");

  await product.getByRole("button", { name: "Add stock" }).click();
  await page.getByLabel("How many arrived").fill("40");
  await page.getByRole("button", { name: "Save" }).click();
  await expect(product).toContainText("45 in stock");
});

test("someone who left can no longer sign in", async ({ page }) => {
  await signInAs(page, "trader");
  await page.goto("/people");
  const phone = `97${String(Date.now()).slice(-8)}`;
  await page.getByRole("button", { name: "Add person" }).click();
  await page.getByLabel("Name").fill(`Temp ${phone}`);
  await page.getByLabel("Mobile number").fill(phone);
  await page.getByLabel(/First PIN/).fill("4321");
  await page.getByRole("dialog").getByRole("button", { name: "Add person" }).click();

  await page.getByRole("button", { name: `Switch off Temp ${phone}` }).click();
  await page.getByRole("dialog").getByRole("button", { name: "Switch off" }).click();
  await expect(page.getByRole("button", { name: `Switch on Temp ${phone}` })).toBeVisible();
  expect((await call(page, "/session", "POST", { phone, pin: "4321" })).status()).toBe(401);
});

test("each role sees only its own pages", async ({ page }) => {
  await signInAs(page, "office");
  await page.goto("/");
  await expect(page).toHaveURL("/orders");
  await expect(page.getByRole("link", { name: "Today" })).toHaveCount(0);
  await page.goto("/today");
  await expect(page.getByText("Only managers and admins see every rep.")).toBeVisible();
  await page.goto("/chaos");
  await expect(page.getByText("Only admins see the Chaos lab.")).toBeVisible();
});
