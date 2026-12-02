import { GeospatialView } from "@/components/sites/geospatial-view";
import { getSession } from "@/lib/auth";
import { getSiteGeospatialSnapshot } from "@/lib/geospatial-api";
import { buildGeospatialModel } from "@/lib/geospatial-model";

export const dynamic = "force-dynamic";

export default async function SiteGeospatialPage() {
  const session = await getSession();
  const organizationId = session.user?.activeOrganizationId ?? null;
  const snapshot = await getSiteGeospatialSnapshot(organizationId);
  const model = buildGeospatialModel(snapshot);

  return <GeospatialView model={model} />;
}
