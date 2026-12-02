import { GatewayView } from "@/components/payments/gateway-view";
import { getSession } from "@/lib/auth";
import { getGatewaySnapshot } from "@/lib/gateway-api";
import { buildGatewayModel } from "@/lib/gateway-model";

export const dynamic = "force-dynamic";

export default async function GatewayPage() {
  const session = await getSession();
  const organizationId = session.user?.activeOrganizationId ?? null;
  const snapshot = await getGatewaySnapshot(organizationId);
  const model = buildGatewayModel(snapshot);

  return <GatewayView model={model} />;
}
