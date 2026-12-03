import { expect, test } from "@playwright/test";

test("operator reaches the latest SLA computations and returns to the first page", async ({ page }) => {
  await page.goto("/sla");
  const navigation = page.getByRole("navigation", { name: "SLA metric pagination" });
  const next = navigation.getByRole("link", { name: "Next page" });
  const previous = navigation.getByRole("link", { name: "Previous page" });
  for (const evidence of ["win-1", "win-21"]) {
    await expect(page.getByText(evidence, { exact: true })).toBeVisible();
    await next.focus();
    await next.press("Enter");
  }
  await expect(page.getByText("win-53", { exact: true })).toBeVisible();
  await page.reload();
  await expect(page.getByText("win-53", { exact: true })).toBeVisible();
  await expect(page.getByText("Insufficient data", { exact: true })).toBeVisible();
  await expect(page.getByText("n/a (0/0)", { exact: true })).toBeVisible();
  await expect(page.getByText("PublicUptimeClaimMode is DISABLED", { exact: false })).toBeVisible();
  await expect(next).toHaveCount(0);
  await previous.click();
  await expect(page.getByText("win-21", { exact: true })).toBeVisible();
  await previous.click();
  await expect(page.getByText("win-1", { exact: true })).toBeVisible();
});

test("invalid and unconfigured continuation links reveal no metrics and offer a first page", async ({ page, request }) => {
  const list = page.getByRole("region", { name: "SLA metric snapshot list" });
  await page.goto("/sla?after=expired");
  await expect(page.getByText("This SLA metric page link is no longer valid.", { exact: false })).toBeVisible();
  await expect(list).toHaveCount(0);
  const fixture = "http://127.0.0.1:4311/__sla-pagination";
  await request.post(fixture + "?configured=false");
  try {
    await page.goto("/sla?after=sla-two");
    await expect(page.getByText("SLA metric pagination is unavailable.", { exact: false })).toBeVisible();
    await expect(list).toHaveCount(0);
    await page.getByRole("link", { name: "First page" }).click();
    await expect(page.getByText("Limited SLA metric list")).toBeVisible();
    await expect(list.getByRole("listitem")).toHaveCount(50);
    await expect(page.getByRole("link", { name: "Next page" })).toHaveCount(0);
  } finally {
    await request.post(fixture + "?configured=true");
  }
});
