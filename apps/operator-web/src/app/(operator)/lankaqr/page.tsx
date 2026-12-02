import { LankaQrView } from "@/components/payments/lankaqr-view";
import { getSession } from "@/lib/auth";
import { getLankaQrSnapshot } from "@/lib/lankaqr-api";
import { buildLankaQrModel } from "@/lib/lankaqr-model";

export const dynamic = "force-dynamic";

export default async function LankaQrPage() {
  const session = await getSession();
  const organizationId = session.user?.activeOrganizationId ?? null;
  const snapshot = await getLankaQrSnapshot(organizationId);
  const model = buildLankaQrModel(snapshot);

  return <LankaQrView model={model} />;
}
