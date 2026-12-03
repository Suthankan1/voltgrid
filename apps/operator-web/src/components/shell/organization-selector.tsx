"use client";

import { useState } from "react";
import { useRouter } from "next/navigation";

interface OrganizationSelectorProps {
  activeOrganizationId: string;
  organizations: { id: string; name: string }[] | null;
}

export function OrganizationSelector({ activeOrganizationId, organizations }: OrganizationSelectorProps) {
  const router = useRouter();
  const [pending, setPending] = useState(false);
  const [error, setError] = useState("");

  const current = organizations?.find(org => org.id === activeOrganizationId);
  if (!organizations?.length || (organizations.length === 1 && current)) {
    return (
      <div className="flex flex-wrap items-center gap-2 px-4 py-2 text-sm">
        <span>Active organization <strong>{current?.name ?? activeOrganizationId}</strong></span>
        {organizations === null && <span role="status">Organization list is unavailable.</span>}
        {organizations?.length === 0 && <span>No active memberships listed.</span>}
      </div>
    );
  }

  async function selectOrganization(organizationId: string) {
    setPending(true);
    setError("");
    try {
      const result = await fetch("/api/auth/switch-org", {
        method: "POST",
        cache: "no-store",
        redirect: "error",
        signal: AbortSignal.timeout(6000),
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ organizationId }),
      });
      if (!result.ok) throw new Error("Organization could not be selected");
      const body: unknown = await result.json();
      if (!body || typeof body !== "object"
          || !("activeOrganizationId" in body) || body.activeOrganizationId !== organizationId) {
        throw new Error("Organization selection returned an invalid response");
      }
      router.replace("/");
      router.refresh();
    } catch {
      setError("Organization could not be selected.");
    } finally {
      setPending(false);
    }
  }

  return (
    <div className="flex flex-wrap items-center gap-2 px-4 py-2 text-sm">
      <label htmlFor="operator-organization">Organization</label>
      <select
        id="operator-organization"
        className="max-w-full rounded-md border px-2 py-1"
        value={current ? activeOrganizationId : ""}
        disabled={pending}
        onChange={(event) => void selectOrganization(event.target.value)}
      >
        {!current && <option disabled value="">{activeOrganizationId} (current)</option>}
        {organizations.map((organization) => (
          <option key={organization.id} value={organization.id}>{organization.name}</option>
        ))}
      </select>
      {error && <span role="alert">{error}</span>}
    </div>
  );
}
