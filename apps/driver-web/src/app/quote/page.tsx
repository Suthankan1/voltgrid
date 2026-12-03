import { DriverShell } from "@/components/driver-shell";
import { PrivateDriverPage } from "@/components/private-driver-page";
import { getSession } from "@/lib/auth";
import { QuoteForm } from "./quote-form";

export const dynamic = "force-dynamic";

export default async function QuotePage({ searchParams }: {
  searchParams: Promise<{ stationId?: string | string[]; evseId?: string | string[] }>;
}) {
  const session = await getSession();
  if (!session.isAuthenticated) return <PrivateDriverPage path="/quote" title="Tariff quote" />;

  const { stationId, evseId } = await searchParams;
  return (
    <DriverShell activePath="/quote">
      <h1>Tariff quote</h1>
      <p className="drv-muted">The Station Service calculates this estimate from the current tariff. Payment capture is disabled.</p>
      <QuoteForm stationId={typeof stationId === "string" ? stationId : ""} evseId={typeof evseId === "string" ? evseId : ""} />
    </DriverShell>
  );
}
