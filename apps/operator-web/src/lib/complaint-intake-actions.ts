"use server";

import { revalidatePath } from "next/cache";
import { intakeComplaint } from "./complaint-support-api";
import type { ComplaintCategory } from "./complaint-support-policy";
import { COMPLAINT_CATEGORIES } from "./complaint-support-policy";

export type ComplaintIntakeActionState =
  | { status: "idle" }
  | {
      status: "accepted";
      ticketId: string;
      referenceCode: string;
      ticketStatus: string;
      slaTimersEnabled: boolean;
      messagingEnabled: boolean;
    }
  | { status: "error"; message: string };

function parseCategory(raw: string): ComplaintCategory | null {
  const value = raw.trim().toUpperCase();
  return (COMPLAINT_CATEGORIES as readonly string[]).includes(value)
    ? (value as ComplaintCategory)
    : null;
}

export async function submitComplaintIntake(
  _prev: ComplaintIntakeActionState,
  formData: FormData,
): Promise<ComplaintIntakeActionState> {
  const organizationId = String(formData.get("organizationId") ?? "").trim();
  const category = parseCategory(String(formData.get("category") ?? ""));
  const subject = String(formData.get("subject") ?? "").trim();
  const details = String(formData.get("details") ?? "").trim();
  const stationId = String(formData.get("stationId") ?? "").trim();
  const transactionId = String(formData.get("transactionId") ?? "").trim();
  const receiptReference = String(formData.get("receiptReference") ?? "").trim();
  const interruptedCharging = formData.get("interruptedCharging") === "on";

  if (!category) {
    return { status: "error", message: "Choose a valid complaint category." };
  }
  if (!subject) {
    return { status: "error", message: "Subject is required." };
  }

  const snapshot = await intakeComplaint({
    organizationId: organizationId || null,
    idempotencyKey: `ops-ui-complaint-${Date.now()}-${Math.random().toString(36).slice(2, 10)}`,
    category,
    subject,
    details: details || null,
    stationId: stationId || null,
    transactionId: transactionId || null,
    receiptReference: receiptReference || null,
    locale: "en",
    interruptedCharging,
  });

  if (snapshot.state !== "accepted") {
    return { status: "error", message: snapshot.message };
  }

  revalidatePath("/help");
  return {
    status: "accepted",
    ticketId: snapshot.result.ticketId,
    referenceCode: snapshot.result.referenceCode,
    ticketStatus: snapshot.result.status,
    slaTimersEnabled: snapshot.result.slaTimersEnabled,
    messagingEnabled: snapshot.result.messagingEnabled,
  };
}
