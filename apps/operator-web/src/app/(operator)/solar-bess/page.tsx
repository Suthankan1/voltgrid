import { SolarBessView } from "@/components/energy/solar-bess-view";
import { getSession } from "@/lib/auth";
import { getSolarBessSnapshot } from "@/lib/solar-bess-api";
import { buildSolarBessModel } from "@/lib/solar-bess-model";

export const dynamic = "force-dynamic";

export default async function SolarBessPage({
  searchParams,
}: {
  searchParams?: Promise<Record<string, string | string[] | undefined>>;
}) {
  const params = searchParams ? await searchParams : {};
  const siteIdParam = params.siteId;
  const siteId = Array.isArray(siteIdParam) ? siteIdParam[0] : siteIdParam;
  const session = await getSession();
  const organizationId = session.user?.activeOrganizationId ?? null;
  const snapshot = await getSolarBessSnapshot({
    organizationId,
    siteId: siteId ?? process.env.OPERATOR_SITE_ID ?? null,
  });
  const model = buildSolarBessModel(snapshot);

  return <SolarBessView model={model} />;
}
