import { WalletView } from "@/components/wallet/wallet-view";
import { getSession } from "@/lib/auth";
import { getWalletSnapshot } from "@/lib/wallet-api";
import { buildWalletModel } from "@/lib/wallet-model";

export const dynamic = "force-dynamic";

export default async function WalletPage() {
  const session = await getSession();
  const organizationId = session.user?.activeOrganizationId ?? null;
  const snapshot = await getWalletSnapshot(organizationId);
  const model = buildWalletModel(snapshot);

  return <WalletView model={model} />;
}
