"use server";

import { getAuthHeaders } from "./auth";

type Complaint = { referenceCode: string; status: "OPEN" | "ASSIGNED" | "RESOLVED" | "CLOSED" };
export type ComplaintState =
  | { state: "idle" }
  | { state: "error"; message: string }
  | { state: "ready"; complaint: Complaint };

const REFERENCE = /^VG-T-[A-Z0-9]{0,8}-[0-9]{6,19}$/;
const CREATE = `mutation DriverIntakeComplaint($input: DriverIntakeComplaintInput!) {
  driverIntakeComplaint(input: $input) { referenceCode status }
}`;
const STATUS = `query DriverComplaintStatus($referenceCode: String!) {
  driverComplaintStatus(referenceCode: $referenceCode) { referenceCode status }
}`;

async function requestComplaint(
  query: string,
  variables: Record<string, unknown>,
  field: "driverIntakeComplaint" | "driverComplaintStatus",
): Promise<Complaint | null> {
  const endpoint = process.env.OPERATIONS_GRAPHQL_URL?.trim();
  const auth = await getAuthHeaders();
  if (!endpoint || !auth.Authorization || !auth["X-Tenant-Id"]) {
    throw new Error("Complaint service or signed session unavailable");
  }
  const response = await fetch(endpoint, {
    method: "POST",
    headers: { "Content-Type": "application/json", ...auth },
    body: JSON.stringify({ query, variables }),
    cache: "no-store",
    redirect: "error",
    signal: AbortSignal.timeout(8000),
  });
  if (!response.ok) throw new Error("Complaint request failed");
  const payload = await response.json() as {
    errors?: unknown[];
    data?: Partial<Record<typeof field, { referenceCode?: unknown; status?: unknown } | null>>;
  };
  const value = payload.data?.[field];
  if (payload.errors?.length || value === undefined) throw new Error("Complaint response unavailable");
  if (value === null) return null;

  const { referenceCode, status } = value;
  if (typeof referenceCode !== "string" || !REFERENCE.test(referenceCode)
      || (status !== "OPEN" && status !== "ASSIGNED" && status !== "RESOLVED" && status !== "CLOSED")) {
    throw new Error("Complaint response invalid");
  }
  return { referenceCode, status };
}

export async function submitDriverComplaint(_previous: ComplaintState, form: FormData): Promise<ComplaintState> {
  const subject = String(form.get("subject") ?? "").trim();
  const details = String(form.get("details") ?? "").trim();
  const locale = String(form.get("locale") ?? "");
  const category = String(form.get("category") ?? "");
  const idempotencyKey = String(form.get("idempotencyKey") ?? "");
  if (!subject || subject.length > 160 || !details || details.length > 2000
      || !["en", "si", "ta"].includes(locale) || !["SESSION", "BILLING", "HARDWARE", "OTHER"].includes(category)
      || !/^[0-9a-f]{8}(?:-[0-9a-f]{4}){3}-[0-9a-f]{12}$/.test(idempotencyKey)) {
    return { state: "error", message: "Enter a subject, description, category and language." };
  }
  try {
    const complaint = await requestComplaint(CREATE, {
      input: { subject, details, locale, category, idempotencyKey },
    }, "driverIntakeComplaint");
    if (complaint) return { state: "ready", complaint };
  } catch {
    // Preserve the submission ID so the driver can retry a lost response safely.
  }
  return { state: "error", message: "We could not confirm your complaint. You can retry this submission." };
}

export async function lookupDriverComplaint(_previous: ComplaintState, form: FormData): Promise<ComplaintState> {
  const referenceCode = String(form.get("referenceCode") ?? "").trim().toUpperCase();
  if (!REFERENCE.test(referenceCode)) {
    return { state: "error", message: "Enter a valid complaint reference." };
  }
  try {
    const complaint = await requestComplaint(STATUS, { referenceCode }, "driverComplaintStatus");
    if (complaint?.referenceCode === referenceCode) return { state: "ready", complaint };
    return { state: "error", message: "No complaint found for that reference." };
  } catch {
    return { state: "error", message: "Complaint status is temporarily unavailable. Try again." };
  }
}
