import { expect, test } from "@playwright/test";

test("outbox navigation reaches older receipts and retraces the current tenant’s pages", async ({ page }) => {
  await page.goto("/admin/notifications");
  const navigation = page.getByRole("navigation", { name: "Notification outbox pagination" });
  const next = navigation.getByRole("link", { name: "Next page" });
  const previous = navigation.getByRole("link", { name: "Previous page" });
  for (const recipient of ["recipient-1", "recipient-21"]) {
    await expect(page.getByRole("cell", { name: recipient, exact: true })).toBeVisible();
    await next.focus();
    await next.press("Enter");
  }
  await expect(page.getByRole("cell", { name: "recipient-53" })).toBeVisible();
  await page.reload();
  await expect(page.getByRole("cell", { name: "recipient-53" })).toBeVisible();
  await expect(page.getByRole("cell", { name: "Not claimed" })).toHaveCount(13);
  await expect(next).toHaveCount(0);
  await previous.click();
  await expect(page.getByRole("cell", { name: "recipient-21", exact: true })).toBeVisible();
  await previous.click();
  await expect(page.getByRole("cell", { name: "recipient-1", exact: true })).toBeVisible();
});

test("initial legacy outbox is bounded and continuation errors offer a fresh start", async ({ page, request }) => {
  await page.goto("/admin/notifications?after=expired");
  await expect(page.getByText("This outbox page link is no longer valid.", { exact: false })).toBeVisible();
  await expect(page.getByRole("table")).toHaveCount(0);
  const fixture = "http://127.0.0.1:4311/__outbox-pagination";
  await request.post(fixture + "?configured=false");
  try {
    await page.goto("/admin/notifications?after=outbox-two");
    await expect(page.getByText("Outbox pagination is unavailable.", { exact: false })).toBeVisible();
    await expect(page.getByRole("table")).toHaveCount(0);
    await page.getByRole("link", { name: "First page" }).click();
    await expect(page.getByText("Limited outbox list")).toBeVisible();
    await expect(page.getByRole("cell", { name: "Not claimed" })).toHaveCount(50);
    await expect(page.getByRole("link", { name: "Next page" })).toHaveCount(0);
  } finally {
    await request.post(fixture + "?configured=true");
  }
});
