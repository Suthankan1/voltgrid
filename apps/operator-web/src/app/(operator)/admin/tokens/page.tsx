import { redirect } from "next/navigation";
import {
  assignAuthorizationTokenAction,
  getAuthorizationTokens,
  issueAuthorizationTokenAction,
  revokeAuthorizationTokenAction,
} from "@/lib/admin-api";
import { getSession } from "@/lib/auth";
import { Alert } from "@/components/ui/alert";
import { Button } from "@/components/ui/button";
import { Card } from "@/components/ui/card";
import { Input } from "@/components/ui/input";
import {
  DISABLED_RFID_TOKEN_GATE,
  interpretRfidTokenGate,
} from "@/lib/rfid-token-policy";
import { revalidatePath } from "next/cache";

export const dynamic = "force-dynamic";

export default async function AuthorizationTokensPage() {
  const session = await getSession();
  if (!session.user) redirect("/login");
  const organizationId = session.user.activeOrganizationId;
  const tokens = await getAuthorizationTokens(organizationId);
  const gate = interpretRfidTokenGate(DISABLED_RFID_TOKEN_GATE);

  async function handleIssue(formData: FormData) {
    "use server";
    const orgId = String(formData.get("organizationId") ?? "");
    const idToken = String(formData.get("idToken") ?? "").trim();
    const displayLabel = String(formData.get("displayLabel") ?? "").trim();
    if (!orgId || !idToken) {
      throw new Error("Organization and RFID/token value are required.");
    }
    await issueAuthorizationTokenAction({
      organizationId: orgId,
      idToken,
      displayLabel: displayLabel || undefined,
    });
    revalidatePath("/admin/tokens");
  }

  async function handleAssign(formData: FormData) {
    "use server";
    const orgId = String(formData.get("organizationId") ?? "");
    const tokenId = String(formData.get("tokenId") ?? "");
    const assignedUserId = String(formData.get("assignedUserId") ?? "").trim();
    const assignedVehicleId = String(formData.get("assignedVehicleId") ?? "").trim();
    if (!orgId || !tokenId) {
      throw new Error("Organization and token are required.");
    }
    await assignAuthorizationTokenAction({
      organizationId: orgId,
      tokenId,
      assignedUserId: assignedUserId || undefined,
      assignedVehicleId: assignedVehicleId || undefined,
    });
    revalidatePath("/admin/tokens");
  }

  async function handleRevoke(formData: FormData) {
    "use server";
    const orgId = String(formData.get("organizationId") ?? "");
    const tokenId = String(formData.get("tokenId") ?? "");
    if (!orgId || !tokenId) {
      throw new Error("Organization and token are required.");
    }
    await revokeAuthorizationTokenAction({ organizationId: orgId, tokenId });
    revalidatePath("/admin/tokens");
  }

  return (
    <div className="space-y-6">
      <div className="border-b border-[color:var(--vg-border)] pb-4">
        <h1 className="text-xl font-bold tracking-tight text-[color:var(--vg-text-primary)] sm:text-2xl">
          RFID / Authorization Tokens
        </h1>
        <p className="mt-1 text-sm text-[color:var(--vg-text-secondary)]">
          AUTH-01 tenant token lifecycle for {organizationId}. Station persists
          fingerprints only; this UI shows token suffixes and never stores raw RFID
          values after submit.
        </p>
      </div>

      <Alert variant="info" announce="none" title="AUTH-01 authorization gates">
        {gate.detail} liveAuthorizeMode=
        <span className="font-mono text-[0.8125rem]">{gate.liveAuthorizeMode}</span>
        ; liveChargerAuthorizeEnabled={String(gate.liveChargerAuthorizeEnabled)};
        commercialActivationWired={String(gate.commercialActivationWired)};
        physicalReaderAcceptanceEnabled=
        {String(gate.physicalReaderAcceptanceEnabled)}.
      </Alert>

      <Alert variant="info" announce="none" title="Raw tokens are not retained">
        Submitted RFID values are forwarded once to Authorization Service for
        fingerprinting. Inventory lists suffixes and assignments only. This UI
        never stores raw RFID after submit.
      </Alert>

      <Card className="space-y-4 p-6">
        <h2 className="text-base font-semibold text-[color:var(--vg-text-primary)]">
          Issue token
        </h2>
        <form action={handleIssue} className="grid gap-3 md:grid-cols-3">
          <input type="hidden" name="organizationId" value={organizationId} />
          <label className="block space-y-1.5 text-sm md:col-span-2">
            <span className="font-medium text-[color:var(--vg-text-secondary)]">
              RFID / id token
            </span>
            <Input name="idToken" required autoComplete="off" />
          </label>
          <label className="block space-y-1.5 text-sm">
            <span className="font-medium text-[color:var(--vg-text-secondary)]">
              Display label
            </span>
            <Input name="displayLabel" autoComplete="off" placeholder="Optional" />
          </label>
          <div className="md:col-span-3">
            <Button type="submit" variant="primary">
              Issue token
            </Button>
          </div>
        </form>
      </Card>

      <Card className="p-6">
        <h2 className="mb-4 text-base font-semibold text-[color:var(--vg-text-primary)]">
          Organization tokens
        </h2>
        {tokens === null ? (
          <p role="status">Authorization tokens could not be loaded.</p>
        ) : tokens.length === 0 ? (
          <p className="py-6 text-center text-sm text-[color:var(--vg-text-secondary)]">
            No tokens issued for this organization yet.
          </p>
        ) : (
          <div className="divide-y divide-[color:var(--vg-border)]">
            {tokens.map(token => (
              <div key={token.tokenId} className="space-y-3 py-4">
                <div className="flex flex-wrap items-start justify-between gap-3">
                  <div>
                    <p className="font-mono text-sm text-[color:var(--vg-text-primary)]">
                      …{token.tokenSuffix || "????"}
                    </p>
                    <p className="text-xs text-[color:var(--vg-text-secondary)]">
                      {token.displayLabel || "Unlabeled"} · {token.status}
                      {token.assignedUserId ? ` · user ${token.assignedUserId}` : ""}
                      {token.assignedVehicleId
                        ? ` · vehicle ${token.assignedVehicleId}`
                        : ""}
                    </p>
                    <p className="mt-1 break-all font-mono text-[0.7rem] text-[color:var(--vg-text-secondary)]">
                      {token.tokenId}
                    </p>
                  </div>
                  {token.status !== "BLOCKED" ? (
                    <form action={handleRevoke}>
                      <input type="hidden" name="organizationId" value={organizationId} />
                      <input type="hidden" name="tokenId" value={token.tokenId} />
                      <Button type="submit" variant="secondary" size="sm">
                        Revoke
                      </Button>
                    </form>
                  ) : null}
                </div>
                {token.status !== "BLOCKED" ? (
                  <form action={handleAssign} className="grid gap-2 md:grid-cols-3">
                    <input type="hidden" name="organizationId" value={organizationId} />
                    <input type="hidden" name="tokenId" value={token.tokenId} />
                    <Input
                      name="assignedUserId"
                      placeholder="Assigned user id"
                      defaultValue={token.assignedUserId ?? ""}
                    />
                    <Input
                      name="assignedVehicleId"
                      placeholder="Assigned vehicle id"
                      defaultValue={token.assignedVehicleId ?? ""}
                    />
                    <Button type="submit" variant="tertiary">
                      Save assignment
                    </Button>
                  </form>
                ) : null}
              </div>
            ))}
          </div>
        )}
      </Card>
    </div>
  );
}
