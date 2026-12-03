import { expect, test } from "@playwright/test";

test("isolated hosted diagnostic fixture fails after rendering anonymous discovery", async ({ page }) => {
  await page.goto("/discover");
  expect(false, "Intentional failure on the CI-012 diagnostic fixture branch").toBe(true);
});
