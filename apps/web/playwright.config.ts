import { defineConfig, devices } from "@playwright/test";

/** The installed one, so there is no browser to download. */
const chrome = { ...devices["Desktop Chrome"], channel: "chrome", viewport: { width: 1440, height: 900 } };

export default defineConfig({
  testDir: "e2e",
  fullyParallel: true,
  workers: 4,
  forbidOnly: !!process.env.CI,
  reporter: process.env.CI ? [["list"], ["html", { open: "never" }]] : "list",
  use: {
    baseURL: process.env.BASE_URL ?? "http://localhost:3000",
    trace: "retain-on-failure",
  },
  projects: [
    { name: "setup", testMatch: /\.setup\.ts$/, use: chrome },
    { name: "chrome", dependencies: ["setup"], use: chrome },
  ],
});
