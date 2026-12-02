"use client";

import { useActionState } from "react";
import { Alert } from "@/components/ui/alert";
import { Button } from "@/components/ui/button";
import {
  Card,
  CardContent,
  CardDescription,
  CardHeader,
  CardTitle,
} from "@/components/ui/card";
import { Input } from "@/components/ui/input";
import { Select } from "@/components/ui/select";
import {
  submitComplaintIntake,
  type ComplaintIntakeActionState,
} from "@/lib/complaint-intake-actions";
import {
  COMPLAINT_CATEGORIES,
  interpretComplaintSupportStatus,
  mayDisplayComplaintSlaTimers,
  maySendComplaintMessages,
  type ComplaintCategory,
} from "@/lib/complaint-support-policy";
import type { ComplaintSupportStatusSnapshot } from "@/lib/complaint-support-api";

const INITIAL: ComplaintIntakeActionState = { status: "idle" };

export interface ComplaintIntakeFormProps {
  organizationId: string | null;
  statusSnapshot: ComplaintSupportStatusSnapshot;
}

export function ComplaintIntakeForm({
  organizationId,
  statusSnapshot,
}: ComplaintIntakeFormProps) {
  const [state, formAction, isPending] = useActionState(
    submitComplaintIntake,
    INITIAL,
  );

  const gates =
    statusSnapshot.state === "live"
      ? interpretComplaintSupportStatus(statusSnapshot.status)
      : null;
  const showSla = mayDisplayComplaintSlaTimers(
    statusSnapshot.state === "live" ? statusSnapshot.status : undefined,
  );
  const showMessaging = maySendComplaintMessages(
    statusSnapshot.state === "live" ? statusSnapshot.status : undefined,
  );

  return (
    <Card
      as="section"
      id="file-complaint"
      aria-labelledby="help-complaint-title"
      padding="md"
      className="scroll-mt-24"
    >
      <CardHeader className="mb-3">
        <div className="min-w-0 flex-1">
          <CardTitle id="help-complaint-title">File a complaint</CardTitle>
          <CardDescription>
            Opens a durable CUSTOMER_COMPLAINT ticket in Operations Service.
            Paid messaging and counsel-approved SLA calendars stay disabled.
          </CardDescription>
        </div>
      </CardHeader>

      <CardContent className="space-y-4">
        {statusSnapshot.state === "unavailable" ? (
          <Alert variant="warning" announce="polite" title="Status unavailable">
            {statusSnapshot.message} Intake may still succeed when Operations
            Service is reachable.
          </Alert>
        ) : (
          <Alert variant="info" announce="none" title="Fail-closed gates">
            Partner integration {gates?.partnerDisabled ? "DISABLED" : "unexpected"}.
            Messaging {gates?.messagingDisabled ? "DISABLED" : "unexpected"}.
            SLA timers {gates?.slaTimersDisabled ? "DISABLED" : "unexpected"}
            {gates?.counselUnverified ? "; counsel verification UNVERIFIED" : ""}.
            No counsel deadlines are displayed.
          </Alert>
        )}

        {showSla || showMessaging ? (
          <Alert variant="error" announce="assertive" title="Unexpected enablement">
            SLA timers or messaging appear enabled. Do not treat this console as
            counsel-approved or provider-live.
          </Alert>
        ) : null}

        {state.status === "accepted" ? (
          <Alert variant="success" announce="polite" title="Complaint recorded">
            Reference{" "}
            <code className="font-mono text-[0.8125rem]">
              {state.referenceCode}
            </code>{" "}
            (ticket{" "}
            <code className="font-mono text-[0.8125rem]">{state.ticketId}</code>,
            status {state.ticketStatus}). Messaging enabled:{" "}
            {String(state.messagingEnabled)}. SLA timers enabled:{" "}
            {String(state.slaTimersEnabled)}.
          </Alert>
        ) : null}

        {state.status === "error" ? (
          <Alert variant="error" announce="assertive" title="Intake failed">
            {state.message}
          </Alert>
        ) : null}

        <form action={formAction} className="grid gap-3 md:grid-cols-2">
          <input
            type="hidden"
            name="organizationId"
            value={organizationId ?? ""}
          />

          <label className="space-y-1.5 md:col-span-1">
            <span className="font-sans text-[0.8125rem] font-semibold text-[color:var(--vg-text-primary)]">
              Category
            </span>
            <Select name="category" required defaultValue="OTHER" disabled={isPending}>
              {COMPLAINT_CATEGORIES.map((category: ComplaintCategory) => (
                <option key={category} value={category}>
                  {category}
                </option>
              ))}
            </Select>
          </label>

          <label className="space-y-1.5 md:col-span-1">
            <span className="font-sans text-[0.8125rem] font-semibold text-[color:var(--vg-text-primary)]">
              Subject
            </span>
            <Input
              name="subject"
              required
              maxLength={200}
              placeholder="Short summary"
              disabled={isPending}
            />
          </label>

          <label className="space-y-1.5 md:col-span-2">
            <span className="font-sans text-[0.8125rem] font-semibold text-[color:var(--vg-text-primary)]">
              Details
            </span>
            <textarea
              name="details"
              rows={4}
              maxLength={4000}
              disabled={isPending}
              className="w-full min-h-24 rounded-[var(--vg-radius-md)] border border-[color:var(--vg-border-control)] bg-[color:var(--vg-surface)] px-3.5 py-2.5 font-sans text-[0.875rem] text-[color:var(--vg-text-primary)] focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-[color:var(--vg-focus)]"
              placeholder="What happened? Include only facts you can share."
            />
          </label>

          <label className="space-y-1.5">
            <span className="font-sans text-[0.8125rem] font-semibold text-[color:var(--vg-text-primary)]">
              Station ID (optional)
            </span>
            <Input name="stationId" mono maxLength={255} disabled={isPending} />
          </label>

          <label className="space-y-1.5">
            <span className="font-sans text-[0.8125rem] font-semibold text-[color:var(--vg-text-primary)]">
              Transaction ID (optional)
            </span>
            <Input name="transactionId" mono maxLength={255} disabled={isPending} />
          </label>

          <label className="space-y-1.5 md:col-span-2">
            <span className="font-sans text-[0.8125rem] font-semibold text-[color:var(--vg-text-primary)]">
              Receipt reference (optional)
            </span>
            <Input name="receiptReference" maxLength={255} disabled={isPending} />
          </label>

          <label className="flex min-h-11 items-center gap-2 md:col-span-2">
            <input
              type="checkbox"
              name="interruptedCharging"
              disabled={isPending}
              className="size-4 rounded border-[color:var(--vg-border-control)]"
            />
            <span className="font-sans text-[0.875rem] text-[color:var(--vg-text-primary)]">
              Charging was interrupted
            </span>
          </label>

          <div className="md:col-span-2">
            <Button type="submit" disabled={isPending || !organizationId}>
              {isPending ? "Submitting…" : "Submit complaint"}
            </Button>
            {!organizationId ? (
              <p className="mt-2 font-sans text-[0.8125rem] text-[color:var(--vg-text-secondary)]">
                Select an active organization before filing a complaint.
              </p>
            ) : null}
          </div>
        </form>
      </CardContent>
    </Card>
  );
}
