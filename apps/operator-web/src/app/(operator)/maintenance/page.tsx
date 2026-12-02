import { PredictiveMaintenanceView } from "@/components/maintenance/predictive-maintenance-view";
import { getSession } from "@/lib/auth";
import { getPredictiveMaintenanceSnapshot } from "@/lib/predictive-maintenance-api";
import { buildPredictiveMaintenanceModel } from "@/lib/predictive-maintenance-model";

export const dynamic = "force-dynamic";

export default async function MaintenanceAnomaliesPage() {
  const session = await getSession();
  const organizationId = session.user?.activeOrganizationId ?? null;
  const snapshot = await getPredictiveMaintenanceSnapshot(organizationId);
  const model = buildPredictiveMaintenanceModel(snapshot);

  return <PredictiveMaintenanceView model={model} />;
}
