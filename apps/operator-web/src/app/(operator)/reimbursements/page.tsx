import { ReimbursementView } from "@/components/fleets/reimbursement-view";
import { getSession } from "@/lib/auth";
import { getReimbursementSnapshot } from "@/lib/reimbursement-api";
import { buildReimbursementModel } from "@/lib/reimbursement-model";

export const dynamic = "force-dynamic";

export default async function FleetReimbursementsPage({
  searchParams,
}: {
  searchParams?: Promise<Record<string, string | string[] | undefined>>;
}) {
  const params = searchParams ? await searchParams : {};
  const fleetIdParam = params.fleetId;
  const fleetId = Array.isArray(fleetIdParam) ? fleetIdParam[0] : fleetIdParam;
  const session = await getSession();
  const organizationId = session.user?.activeOrganizationId ?? null;
  const snapshot = await getReimbursementSnapshot({
    organizationId,
    fleetId: fleetId ?? process.env.OPERATOR_FLEET_ID ?? null,
  });
  const model = buildReimbursementModel(snapshot);

  return <ReimbursementView model={model} />;
}
