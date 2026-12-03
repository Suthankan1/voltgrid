import { expect, test } from "@playwright/test";

test("operator reaches the newest queued flag and returns to the earliest page", async ({ page }) => {
  await page.goto("/risk");
  const navigation = page.getByRole("navigation", { name: "Risk queue pagination" });
  const next = navigation.getByRole("link", { name: "Next page" });
  const previous = navigation.getByRole("link", { name: "Previous page" });
  for (const evidence of ["flag-op-1", "flag-op-21"]) {
    await expect(page.getByText(evidence, { exact: true })).toBeVisible();
    await next.focus();
    await next.press("Enter");
  }
  await expect(page.getByText("flag-op-53", { exact: true })).toBeVisible();
  await page.reload();
  await expect(page.getByText("flag-op-53", { exact: true })).toBeVisible();
  await expect(page.getByText("[REDACTED]", { exact: true })).toHaveCount(13);
  await expect(page.getByText("Queued flags require human review", { exact: false })).toBeVisible();
  await expect(next).toHaveCount(0);
  await previous.click();
  await expect(page.getByText("flag-op-21", { exact: true })).toBeVisible();
  await previous.click();
  await expect(page.getByText("flag-op-1", { exact: true })).toBeVisible();
});

test("invalid and unconfigured continuation links reveal no flags and offer a first page", async ({ page, request }) => {
  const list = page.getByRole("region", { name: "Fraud risk flag list" });
  await page.goto("/risk?after=expired");
  await expect(page.getByText("This risk queue page link is no longer valid.", { exact: false })).toBeVisible();
  await expect(list).toHaveCount(0);
  const fixture = "http://127.0.0.1:4311/__risk-pagination";
  await request.post(fixture + "?configured=false");
  try {
    await page.goto("/risk?after=risk-20");
    await expect(page.getByText("Risk queue pagination is unavailable.", { exact: false })).toBeVisible();
    await expect(list).toHaveCount(0);
    await page.getByRole("link", { name: "First page" }).click();
    await expect(page.getByText("Limited risk queue")).toBeVisible();
    await expect(list.getByRole("listitem")).toHaveCount(50);
    await expect(page.getByRole("link", { name: "Next page" })).toHaveCount(0);
  } finally {
    await request.post(fixture + "?configured=true");
  }
});
