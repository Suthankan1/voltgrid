import { V2gView } from "@/components/energy/v2g-view";
import { getSession } from "@/lib/auth";
import { getV2gSnapshot } from "@/lib/v2g-api";
import { buildV2gModel } from "@/lib/v2g-model";

export const dynamic = "force-dynamic";

export default async function V2gPage({
  searchParams,
}: {
  searchParams?: Promise<Record<string, string | string[] | undefined>>;
}) {
  const params = searchParams ? await searchParams : {};
  const siteIdParam = params.siteId;
  const siteId = Array.isArray(siteIdParam) ? siteIdParam[0] : siteIdParam;
  const session = await getSession();
  const organizationId = session.user?.activeOrganizationId ?? null;
  const snapshot = await getV2gSnapshot({
    organizationId,
    siteId: siteId ?? process.env.OPERATOR_SITE_ID ?? null,
  });
  const model = buildV2gModel(snapshot);

  return <V2gView model={model} />;
}
