import { MicromobilityView } from "@/components/energy/micromobility-view";
import { getSession } from "@/lib/auth";
import { getMicromobilitySnapshot } from "@/lib/micromobility-api";
import { buildMicromobilityModel } from "@/lib/micromobility-model";

export const dynamic = "force-dynamic";

export default async function MicromobilityPage({
  searchParams,
}: {
  searchParams?: Promise<Record<string, string | string[] | undefined>>;
}) {
  const params = searchParams ? await searchParams : {};
  const stationIdParam = params.stationId;
  const evseIdParam = params.evseId;
  const stationId = Array.isArray(stationIdParam) ? stationIdParam[0] : stationIdParam;
  const evseId = Array.isArray(evseIdParam) ? evseIdParam[0] : evseIdParam;
  const session = await getSession();
  const organizationId = session.user?.activeOrganizationId ?? null;
  const snapshot = await getMicromobilitySnapshot({
    organizationId,
    stationId: stationId ?? process.env.OPERATOR_STATION_ID ?? null,
    evseId: evseId ?? process.env.OPERATOR_EVSE_ID ?? null,
  });
  const model = buildMicromobilityModel(snapshot);

  return <MicromobilityView model={model} />;
}
