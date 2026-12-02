import { PageHeader } from "@/components/shell/page-header";
import { Alert } from "@/components/ui/alert";
import { EmptyState } from "@/components/ui/empty-state";
import { MetricCard } from "@/components/ui/metric-card";
import type { GeospatialPresentationModel } from "@/lib/geospatial-model";

export interface GeospatialViewProps {
  model: GeospatialPresentationModel;
}

/**
 * CORE-02 site geospatial chrome — licensed map tiles stay DISABLED.
 */
export function GeospatialView({ model }: GeospatialViewProps) {
  return (
    <div className="space-y-6">
      <PageHeader
        title="Site geospatial"
        description="Review optional site coordinates and accessibility status. Licensed map tiles stay disabled; unknown remains unknown."
      />

      <Alert variant="info" announce="none" title="Geospatial gates">
        {model.gate.detail} mapProviderMode=
        <span className="font-mono text-[0.8125rem]">{model.gate.mapProviderMode}</span>
        ; licensedMapTiles={String(model.gate.licensedMapTiles)}; commercialActivationWired=
        {String(model.gate.commercialActivationWired)}.
      </Alert>

      <section aria-label="Geospatial summary" className="grid gap-4 sm:grid-cols-3">
        <MetricCard
          label="Sites"
          value={model.siteCount}
          description={
            model.availability === "missing"
              ? "Organization context required"
              : model.availability === "unavailable"
                ? "Site geospatial could not be loaded"
                : "Active-organization sites"
          }
        />
        <MetricCard
          label="Known coordinates"
          value={model.knownCoordinateCount}
          description="Paired latitude/longitude only"
        />
        <MetricCard
          label="Licensed map tiles"
          value="Disabled"
          description={`Honest render=${String(model.mapTilesHonest)}`}
        />
      </section>

      {model.availability === "unavailable" || model.availability === "missing" ? (
        <Alert variant="error" announce="assertive" title="Unable to load site geospatial">
          {model.errorMessage ?? "Site geospatial data could not be loaded. Try again shortly."}
        </Alert>
      ) : null}

      {model.availability === "empty" ? (
        <EmptyState
          headingAs="h2"
          kind="empty"
          title="No sites reported"
          description="Station Service returned no sites for this organization. Coordinates stay unknown until operators supply a valid pair; licensed map tiles stay DISABLED."
        />
      ) : null}

      {model.availability === "live" ? (
        <section aria-label="Site geospatial inventory" className="space-y-3">
          <h2 className="font-sans text-[1rem] font-semibold leading-[1.5rem] text-[color:var(--vg-text-primary)]">
            Sites · {model.unknownCoordinateCount} unknown
          </h2>
          <ul className="divide-y divide-[color:var(--vg-border)] border border-[color:var(--vg-border)] bg-[color:var(--vg-surface)]">
            {model.items.map(item => (
              <li key={item.id} className="px-4 py-4">
                <div className="flex flex-wrap items-baseline justify-between gap-2">
                  <p className="font-sans text-[0.9375rem] font-medium leading-[1.375rem] text-[color:var(--vg-text-primary)]">
                    {item.name}
                  </p>
                  <p className="font-sans text-[0.75rem] uppercase tracking-[0.04em] text-[color:var(--vg-text-secondary)]">
                    {item.coordinateKind} · accessibility {item.accessibilityStatus}
                  </p>
                </div>
                <dl className="mt-2 flex flex-wrap gap-x-4 gap-y-1 font-sans text-[0.75rem] leading-[1.125rem] text-[color:var(--vg-text-secondary)]">
                  <div>
                    <dt className="inline">Site ID: </dt>
                    <dd className="inline font-mono">{item.id}</dd>
                  </div>
                  <div>
                    <dt className="inline">Status: </dt>
                    <dd className="inline font-mono">{item.status}</dd>
                  </div>
                  <div>
                    <dt className="inline">Coordinates: </dt>
                    <dd className="inline font-mono">{item.coordinateLabel}</dd>
                  </div>
                  <div>
                    <dt className="inline">Timezone: </dt>
                    <dd className="inline font-mono">{item.timezone ?? "—"}</dd>
                  </div>
                  <div>
                    <dt className="inline">Source: </dt>
                    <dd className="inline font-mono">{item.coordinateSource ?? "—"}</dd>
                  </div>
                  <div>
                    <dt className="inline">Metadata version: </dt>
                    <dd className="inline font-mono">{item.metadataVersion}</dd>
                  </div>
                  <div>
                    <dt className="inline">Map tiles claim: </dt>
                    <dd className="inline font-mono">
                      {String(item.mapTilesClaim)} (treated as false)
                    </dd>
                  </div>
                </dl>
              </li>
            ))}
          </ul>
        </section>
      ) : null}
    </div>
  );
}
