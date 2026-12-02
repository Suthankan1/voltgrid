import type { SessionDetailPresentationModel } from "@/lib/session-detail-model";
import type { SessionReceiptPresentationModel } from "@/lib/session-receipt-model";
import { SessionDetailHeader } from "./session-detail-header";
import { SessionDetailMeasurements } from "./session-detail-measurements";
import { SessionDetailOverview } from "./session-detail-overview";
import { SessionDetailTechnical } from "./session-detail-technical";
import { SessionReceiptPanel } from "./session-receipt-panel";

export interface SessionDetailViewProps {
  model: SessionDetailPresentationModel;
  receipt?: SessionReceiptPresentationModel | null;
}

/**
 * Coordinates the canonical charging session workspace across Overview,
 * Measurements, and Technical details sections.
 */
export function SessionDetailView({
  model,
  receipt = null,
}: SessionDetailViewProps) {
  return (
    <div className="space-y-6">
      <SessionDetailHeader model={model} />

      {model.activeSection === "measurements" ? (
        <SessionDetailMeasurements model={model} />
      ) : model.activeSection === "technical" ? (
        <SessionDetailTechnical model={model} />
      ) : (
        <>
          <SessionDetailOverview model={model} />
          {receipt ? <SessionReceiptPanel model={receipt} /> : null}
        </>
      )}
    </div>
  );
}
