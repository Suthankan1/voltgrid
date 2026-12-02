import { TariffView } from "@/components/payments/tariff-view";
import { getSession } from "@/lib/auth";
import { getTariffSnapshot } from "@/lib/tariff-api";
import { buildTariffModel } from "@/lib/tariff-model";

export const dynamic = "force-dynamic";

export default async function TariffsPage() {
  const session = await getSession();
  const organizationId = session.user?.activeOrganizationId ?? null;
  const snapshot = await getTariffSnapshot(organizationId);
  const model = buildTariffModel(snapshot);

  return <TariffView model={model} />;
}
