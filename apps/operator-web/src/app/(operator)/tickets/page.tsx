import { TicketsTriageView } from "@/components/tickets/tickets-triage-view";
import { getSession } from "@/lib/auth";
import { getOperationalTicketsSnapshot } from "@/lib/operational-tickets-api";
import { buildOperationalTicketsModel } from "@/lib/operational-tickets-model";

export const dynamic = "force-dynamic";

export default async function TicketsPage() {
  const session = await getSession();
  const organizationId = session.user?.activeOrganizationId ?? null;
  const snapshot = await getOperationalTicketsSnapshot(organizationId);
  const model = buildOperationalTicketsModel(snapshot);

  return <TicketsTriageView model={model} />;
}
