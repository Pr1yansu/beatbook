import { expect, test as setup } from "@playwright/test";
import { call, comeWithGoogle, fillRegistration, openCompany, people, signInAs, tryToSignIn } from "./helpers";

// What the other tests need, one after the other. Each step runs once per database.
setup.describe.configure({ mode: "serial" });

setup("somebody runs Beatbook", async ({ page }) => {
  setup.skip((await tryToSignIn(page, "owner")).ok(), "They are here already");

  // The address in e2e/compose.yaml. It needs no approval, because Google has confirmed it.
  await page.goto("/register");
  await comeWithGoogle(page, "owner@beatbook.test");
  await expect(page.getByRole("status")).toContainText("You register with owner@beatbook.test (Google)");
  await fillRegistration(page, { company: "Beatbook HQ", name: "Priya Nair", phone: people.owner });
  await expect(page).toHaveURL(/\/platform$/);
});

setup("a company that isn't the demo", async ({ page }) => {
  setup.skip((await tryToSignIn(page, "clerk")).ok(), "It is here already");

  await signInAs(page, "owner");
  await openCompany(page, { company: "Nagar Traders", name: "Sunil Nagar", phone: people.trader });
  await signInAs(page, "trader");
  for (const [name, phone, role] of [
    ["Leela Bhosale", people.lead, "MANAGER"],
    ["Omkar Shinde", people.clerk, "OFFICE"],
  ]) {
    const added = await call(page, "/people", "POST", { name, phone, role, area: null, pin: "1234" });
    expect(added.ok()).toBe(true);
  }
});
