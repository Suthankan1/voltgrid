import { CorporateAllowanceView } from "@/components/fleets/corporate-allowance-view";
import { getSession } from "@/lib/auth";
import { getCorporateAllowanceSnapshot } from "@/lib/corporate-allowance-api";
import { buildCorporateAllowanceModel } from "@/lib/corporate-allowance-model";

export const dynamic = "force-dynamic";

export default async function CorporateAllowancesPage({
  searchParams,
}: {
  searchParams?: Promise<Record<string, string | string[] | undefined>>;
}) {
  const params = searchParams ? await searchParams : {};
  const fleetIdParam = params.fleetId;
  const fleetId = Array.isArray(fleetIdParam) ? fleetIdParam[0] : fleetIdParam;
  const session = await getSession();
  const organizationId = session.user?.activeOrganizationId ?? null;
  const snapshot = await getCorporateAllowanceSnapshot({
    organizationId,
    fleetId: fleetId ?? process.env.OPERATOR_FLEET_ID ?? null,
  });
  const model = buildCorporateAllowanceModel(snapshot);

  return <CorporateAllowanceView model={model} />;
}
