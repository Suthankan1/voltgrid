import { PartnerApiView } from "@/components/partners/partner-api-view";
import { getSession } from "@/lib/auth";
import { getPartnerApiSnapshot } from "@/lib/partner-api";
import { buildPartnerApiModel } from "@/lib/partner-api-model";

export const dynamic = "force-dynamic";

export default async function PartnerApiPage() {
  const session = await getSession();
  const organizationId = session.user?.activeOrganizationId ?? null;
  const snapshot = await getPartnerApiSnapshot(organizationId);
  const model = buildPartnerApiModel(snapshot);

  return <PartnerApiView model={model} />;
}
