import { LoadManagementView } from "@/components/energy/load-management-view";
import { getSession } from "@/lib/auth";
import { getLoadManagementSnapshot } from "@/lib/load-management-api";
import { buildLoadManagementModel } from "@/lib/load-management-model";

export const dynamic = "force-dynamic";

export default async function LoadManagementPage({
  searchParams,
}: {
  searchParams?: Promise<Record<string, string | string[] | undefined>>;
}) {
  const params = searchParams ? await searchParams : {};
  const siteIdParam = params.siteId;
  const siteId = Array.isArray(siteIdParam) ? siteIdParam[0] : siteIdParam;
  const session = await getSession();
  const organizationId = session.user?.activeOrganizationId ?? null;
  const snapshot = await getLoadManagementSnapshot({
    organizationId,
    siteId: siteId ?? process.env.OPERATOR_SITE_ID ?? null,
  });
  const model = buildLoadManagementModel(snapshot);

  return <LoadManagementView model={model} />;
}
