import type {
  OperationalTicket,
  OperationalTicketsSnapshot,
} from "./operational-tickets-api";
import {
  interpretOperationalTicketPartnerMode,
  ticketPartnerClaimIsHonest,
  type PartnerGateInterpretation,
} from "./operational-tickets-policy";
import { buildStationHref } from "./routes";

export type TicketQueueAvailability = "live" | "unavailable" | "empty";

export type TicketListItemPresentation = {
  id: string;
  referenceCode: string;
  subject: string;
  status: OperationalTicket["status"];
  severity: OperationalTicket["severity"];
  source: OperationalTicket["source"];
  updatedAt: string;
  stationId: string | null;
  stationHref: string | null;
  transactionId: string | null;
  assigneeSubjectId: string | null;
  partnerClaimHonest: boolean;
};

export type OperationalTicketsPresentationModel = {
  availability: TicketQueueAvailability;
  errorMessage: string | null;
  partnerGate: PartnerGateInterpretation;
  openCount: number | null;
  assignedCount: number | null;
  items: TicketListItemPresentation[];
};

function countByStatus(
  tickets: OperationalTicket[],
  status: OperationalTicket["status"],
): number {
  return tickets.filter((ticket) => ticket.status === status).length;
}

function toListItem(ticket: OperationalTicket, returnPath: string): TicketListItemPresentation {
  return {
    id: ticket.id,
    referenceCode: ticket.referenceCode,
    subject: ticket.subject,
    status: ticket.status,
    severity: ticket.severity,
    source: ticket.source,
    updatedAt: ticket.updatedAt,
    stationId: ticket.stationId,
    stationHref: ticket.stationId
      ? `${buildStationHref(ticket.stationId)}?returnTo=${encodeURIComponent(returnPath)}`
      : null,
    transactionId: ticket.transactionId,
    assigneeSubjectId: ticket.assigneeSubjectId,
    partnerClaimHonest: ticketPartnerClaimIsHonest(ticket),
  };
}

/**
 * Builds the OPS-02 triage presentation model without inventing tickets,
 * partner bridges, or Alertmanager auto-intake.
 */
export function buildOperationalTicketsModel(
  snapshot: OperationalTicketsSnapshot,
  returnPath = "/tickets",
): OperationalTicketsPresentationModel {
  if (snapshot.state === "unavailable") {
    return {
      availability: "unavailable",
      errorMessage: snapshot.message,
      partnerGate: interpretOperationalTicketPartnerMode(null),
      openCount: null,
      assignedCount: null,
      items: [],
    };
  }

  const partnerGate = interpretOperationalTicketPartnerMode(snapshot.partnerMode);
  if (snapshot.tickets.length === 0) {
    return {
      availability: "empty",
      errorMessage: null,
      partnerGate,
      openCount: 0,
      assignedCount: 0,
      items: [],
    };
  }

  return {
    availability: "live",
    errorMessage: null,
    partnerGate,
    openCount: countByStatus(snapshot.tickets, "OPEN"),
    assignedCount: countByStatus(snapshot.tickets, "ASSIGNED"),
    items: snapshot.tickets.map(ticket => toListItem(ticket, returnPath)),
  };
}
