import { expect, test } from "@playwright/test";

test("operator can reach the newest alert and return to the oldest across three pages", async ({ page }) => {
  await page.goto("/maintenance");
  const navigation = page.getByRole("navigation", { name: "Maintenance alert pagination" });
  const next = navigation.getByRole("link", { name: "Next page" });
  const previous = navigation.getByRole("link", { name: "Previous page" });
  for (const evidence of ["Fixture alert 1", "Fixture alert 21"]) {
    await expect(page.getByText(evidence, { exact: true })).toBeVisible();
    await next.focus();
    await next.press("Enter");
  }
  await expect(page.getByText("Fixture alert 53", { exact: true })).toBeVisible();
  await page.reload();
  await expect(page.getByText("Fixture alert 53", { exact: true })).toBeVisible();
  await expect(page.getByText("DISMISSED", { exact: true })).toBeVisible();
  await expect(page.getByText("AutomatedShutdownMode is DISABLED.", { exact: false })).toBeVisible();
  await expect(next).toHaveCount(0);
  await previous.click();
  await expect(page.getByText("Fixture alert 21", { exact: true })).toBeVisible();
  await previous.click();
  await expect(page.getByText("Fixture alert 1", { exact: true })).toBeVisible();
});

test("invalid and unconfigured continuation links reveal no alerts and offer a first page", async ({ page, request }) => {
  const list = page.getByRole("region", { name: "Maintenance anomaly alert list" });
  await page.goto("/maintenance?after=expired");
  await expect(page.getByText("This maintenance alert page link is no longer valid.", { exact: false })).toBeVisible();
  await expect(list).toHaveCount(0);
  const fixture = "http://127.0.0.1:4311/__maintenance-pagination";
  await request.post(fixture + "?configured=false");
  try {
    await page.goto("/maintenance?after=maintenance-two");
    await expect(page.getByText("Maintenance alert pagination is unavailable.", { exact: false })).toBeVisible();
    await expect(list).toHaveCount(0);
    await page.getByRole("link", { name: "First page" }).click();
    await expect(page.getByText("Limited maintenance alert list")).toBeVisible();
    await expect(list.getByRole("listitem")).toHaveCount(50);
    await expect(page.getByRole("link", { name: "Next page" })).toHaveCount(0);
  } finally {
    await request.post(fixture + "?configured=true");
  }
});
