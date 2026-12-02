import { SmartChargingView } from "@/components/energy/smart-charging-view";
import { getSession } from "@/lib/auth";
import { getSmartChargingSnapshot } from "@/lib/smart-charging-api";
import { buildSmartChargingModel } from "@/lib/smart-charging-model";

export const dynamic = "force-dynamic";

export default async function SmartChargingPage({
  searchParams,
}: {
  searchParams?: Promise<Record<string, string | string[] | undefined>>;
}) {
  const params = searchParams ? await searchParams : {};
  const siteIdParam = params.siteId;
  const siteId = Array.isArray(siteIdParam) ? siteIdParam[0] : siteIdParam;
  const session = await getSession();
  const organizationId = session.user?.activeOrganizationId ?? null;
  const snapshot = await getSmartChargingSnapshot({
    organizationId,
    siteId: siteId ?? process.env.OPERATOR_SITE_ID ?? null,
  });
  const model = buildSmartChargingModel(snapshot);

  return <SmartChargingView model={model} />;
}
