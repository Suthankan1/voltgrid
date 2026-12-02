import { OcpiView } from "@/components/integrations/ocpi-view";
import { getSession } from "@/lib/auth";
import { getOcpiSnapshot } from "@/lib/ocpi-api";
import { buildOcpiModel } from "@/lib/ocpi-model";

export const dynamic = "force-dynamic";

export default async function OcpiReadinessPage() {
  const session = await getSession();
  const organizationId = session.user?.activeOrganizationId ?? null;
  const snapshot = await getOcpiSnapshot(organizationId);
  const model = buildOcpiModel(snapshot);

  return <OcpiView model={model} />;
}
