import { expect, test } from "@playwright/test";
import { signIn } from "./sign-in";

test.use({ storageState: { cookies: [], origins: [] } });

test("the organization picker keeps session context and uses memberships supplied by Station", async ({ page, baseURL }) => {
  await signIn(page, baseURL!);
  const picker = page.getByRole("combobox", { name: "Organization", exact: true });
  async function showList(state: string) {
    const response = await page.request.post("http://127.0.0.1:4311/__organizations", { params: { state } });
    expect(response.status()).toBe(204);
    await page.goto("/admin/organizations");
  }

  try {
    for (const state of ["UNAVAILABLE", "MALFORMED"]) {
      await showList(state);
      await expect(picker).toHaveCount(0);
      await expect(page.getByText("Active organization org_fixture_a")).toBeVisible();
      await expect(page.getByText("Organization list is unavailable.")).toHaveCount(2);
      await expect(page.getByText("VoltGrid Default Operations")).toHaveCount(0);
      await page.goto("/admin");
      await expect(page.locator("section").filter({ has: page.getByText("Tenant Organizations", { exact: true }) })).toContainText("Unavailable");
    }

    await showList("EMPTY");
    await expect(picker).toHaveCount(0);
    await expect(page.getByText("No active memberships listed.")).toBeVisible();
    await expect(page.getByText("No organizations found.")).toBeVisible();

    await showList("SINGLE");
    await expect(picker).toHaveCount(0);
    await expect(page.getByText("Active organization Test Operations")).toBeVisible();

    await showList("ALTERNATIVE");
    await expect(picker).toHaveValue("");
    await expect(picker.getByRole("option", { name: "org_fixture_a (current)" })).toBeDisabled();
    await expect(picker.getByRole("option", { name: "Other Operations" })).toBeEnabled();

    await showList("MULTIPLE");
    await expect(picker).toHaveValue("org_fixture_a");
    await expect(picker.getByRole("option")).toHaveCount(2);
    const switchResponse = page.waitForResponse(response =>
      response.url().endsWith("/api/auth/switch-org") && response.request().method() === "POST");
    await picker.selectOption("org_fixture_b");
    expect((await switchResponse).status()).toBe(200);
    await expect(picker).toHaveValue("org_fixture_b");
    const session = await page.request.get("/api/auth/session");
    expect(await session.json()).toMatchObject({ user: { activeOrganizationId: "org_fixture_b" } });
  } finally {
    await page.request.post("http://127.0.0.1:4311/__organizations", { params: { state: "SINGLE" } });
  }
});
