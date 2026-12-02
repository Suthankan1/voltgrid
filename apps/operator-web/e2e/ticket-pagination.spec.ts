import { test, expect } from "@playwright/test";

test("tickets traverse four pages, keep the station return path, and retrace after reload", async ({ page }) => {
  await page.goto("/tickets");
  const next = page.getByRole("link", { name: "Next page", exact: true });
  const previous = page.getByRole("link", { name: "Previous page", exact: true });
  for (const reference of ["0001", "0021", "0041"]) {
    await expect(page.getByText(`OPS-2026-${reference}`)).toBeVisible();
    await next.focus();
    await next.press("Enter");
  }
  await expect(page.getByText("OPS-2026-0061")).toBeVisible();
  await expect(next).toHaveCount(0);
  const deepPage = page.url();
  await page.reload();
  await page.getByRole("region", { name: "Operational ticket list" }).getByRole("link", { name: "CP-1" }).click();
  await page.getByRole("link", { name: "Back to tickets" }).click();
  await expect(page).toHaveURL(deepPage);
  for (const reference of ["0041", "0021", "0001"]) {
    await previous.click();
    await expect(page.getByText(`OPS-2026-${reference}`)).toBeVisible();
  }
  await expect(previous).toHaveCount(0);
});

test("a shared ticket URL can go back one page and restart without tab history", async ({ page }) => {
  await page.goto("/tickets?after=cursor-four&from=cursor-three");
  await expect(page.getByText("OPS-2026-0061")).toBeVisible();
  await page.getByRole("link", { name: "Previous page" }).click();
  await expect(page.getByText("OPS-2026-0041")).toBeVisible();
  await expect(page.getByRole("link", { name: "Previous page" })).toHaveCount(0);
  await page.getByRole("link", { name: "First page" }).click();
  await expect(page.getByText("OPS-2026-0001")).toBeVisible();
});

test("an invalid ticket cursor shows recovery without showing the first page as a continuation", async ({ page }) => {
  await page.goto("/tickets?after=expired");
  await expect(page.getByRole("alert").filter({ hasText: "Unable to load tickets" })).toContainText("no longer valid");
  await expect(page.getByRole("region", { name: "Operational ticket list" })).toHaveCount(0);
  await page.getByRole("link", { name: "First page" }).click();
  await expect(page.getByText("OPS-2026-0001")).toBeVisible();
});

test("unconfigured pagination labels the legacy cap and protects continuation pages", async ({ page, request }) => {
  const fixture = "http://127.0.0.1:4311/__ticket-pagination";
  await request.post(fixture + "?configured=false");
  try {
    await page.goto("/tickets?after=cursor-two");
    await expect(page.getByText("Ticket pagination is unavailable.", { exact: false })).toBeVisible();
    await expect(page.getByRole("region", { name: "Operational ticket list" })).toHaveCount(0);
    await page.getByRole("link", { name: "First page" }).click();
    await expect(page.getByText("Limited ticket list")).toBeVisible();
    await expect(page.getByRole("region", { name: "Operational ticket list" }).getByRole("listitem")).toHaveCount(50);
    await expect(page.getByRole("link", { name: "Next page" })).toHaveCount(0);
  } finally {
    await request.post(fixture + "?configured=true");
  }
});
