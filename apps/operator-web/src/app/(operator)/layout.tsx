import { headers } from "next/headers";
import { redirect } from "next/navigation";
import { AppShell } from "@/components/shell/app-shell";
import { OrganizationSelector } from "@/components/shell/organization-selector";
import { getOrganizations } from "@/lib/admin-api";
import { getSession } from "@/lib/auth";
import { operatorReturnPath } from "@/lib/routes";

export default async function OperatorLayout({ children }: { children: React.ReactNode }) {
  const session = await getSession();
  if (!session.user) {
    const destination = operatorReturnPath((await headers()).get("x-voltgrid-return-path"));
    redirect(destination === "/" ? "/login" : `/login?returnTo=${encodeURIComponent(destination)}`);
  }
  const organizations = await getOrganizations();
  return (
    <AppShell>
      <OrganizationSelector
        activeOrganizationId={session.user.activeOrganizationId}
        organizations={organizations?.filter((organization) => organization.status === "ACTIVE") ?? null}
      />
      {children}
    </AppShell>
  );
}
