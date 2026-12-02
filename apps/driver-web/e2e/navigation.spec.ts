import AxeBuilder from "@axe-core/playwright";
import { expect, test } from "@playwright/test";

test("keyboard navigation reaches private pages and preserves the sign-in destination", async ({ page }) => {
  await page.goto("/discover");
  const disclosure = page.getByText("More destinations", { exact: true });
  await page.keyboard.press("Tab");
  await expect(page.getByRole("link", { name: "Skip to content" })).toBeFocused();
  await page.keyboard.press("Tab");
  await expect(disclosure).toBeFocused();
  await page.keyboard.press("Enter");
  const menu = page.getByRole("navigation", { name: "More destinations" });
  await expect(menu).toBeVisible();
  const vehicles = menu.getByRole("link", { name: "Vehicles" });
  for (let index = 0; index < await menu.getByRole("link").count(); index++) {
    await page.keyboard.press("Tab");
    if (await vehicles.evaluate(link => link === document.activeElement)) break;
  }
  await expect(vehicles).toBeFocused();
  await page.keyboard.press("Enter");
  await expect(page).toHaveURL(/\/vehicles$/);
  await expect(page.getByRole("heading", { name: "Sign in required" })).toBeVisible();
  await page.getByRole("main").getByRole("link", { name: "Continue to sign in", exact: true }).click();
  await expect(page).toHaveURL(/\/sign-in\?returnTo=%2Fvehicles$/);
});

test("discovery and its expanded navigation fit the viewport and pass automated accessibility checks", async ({ page }) => {
  await page.goto("/discover");
  await page.getByText("More destinations", { exact: true }).click();
  const fits = await page.evaluate(() => document.documentElement.scrollWidth <= document.documentElement.clientWidth);
  expect(fits).toBe(true);
  const results = await new AxeBuilder({ page })
    .withTags(["wcag2a", "wcag2aa", "wcag21a", "wcag21aa"])
    .analyze();
  expect(results.violations).toEqual([]);
});

test("all private destinations offer a return link through sign-in", async ({ page }) => {
  for (const route of ["history", "session", "payment", "reservations", "route", "waitlist", "vehicles"]) {
    await page.goto(`/${route}`);
    const link = page.getByRole("main").getByRole("link", { name: "Continue to sign in" });
    await expect(link).toHaveAttribute("href", `/sign-in?returnTo=%2F${route}`);
  }
});
