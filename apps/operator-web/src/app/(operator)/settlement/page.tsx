import { SettlementExportView } from "@/components/settlement/settlement-export-view";
import { getSession } from "@/lib/auth";
import { getSettlementExportSnapshot } from "@/lib/settlement-export-api";
import { buildSettlementExportModel } from "@/lib/settlement-export-model";

export const dynamic = "force-dynamic";

export default async function SettlementExportPage() {
  const session = await getSession();
  const organizationId = session.user?.activeOrganizationId ?? null;
  const snapshot = await getSettlementExportSnapshot(organizationId);
  const model = buildSettlementExportModel(snapshot);

  return <SettlementExportView model={model} />;
}
