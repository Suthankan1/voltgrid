"use client";

import { useActionState, useEffect, useRef, useState } from "react";
import { lookupDriverComplaint, submitDriverComplaint, type ComplaintState } from "@/lib/driver-complaint-actions";

const STATUSES = { OPEN: "Open", ASSIGNED: "Assigned", RESOLVED: "Resolved", CLOSED: "Closed" };

function ComplaintFeedback({ result, pending, loading }: { result: ComplaintState; pending: boolean; loading: string }) {
  const feedback = useRef<HTMLDivElement>(null);
  useEffect(() => {
    if (!pending && result.state !== "idle") feedback.current?.focus();
  }, [pending, result]);
  return (
    <div ref={feedback} role="status" tabIndex={-1} aria-busy={pending}>
      {pending ? loading : result.state === "error" ? result.message : result.state === "ready" ? (
        <p>Complaint {result.complaint.referenceCode} · {STATUSES[result.complaint.status]}</p>
      ) : null}
    </div>
  );
}

export function ComplaintForms({ idempotencyKey }: { idempotencyKey: string }) {
  const [submissionKey] = useState(idempotencyKey);
  const [submission, submit, isSubmitting] = useActionState(submitDriverComplaint, { state: "idle" });
  const [lookup, find, isFinding] = useActionState(lookupDriverComplaint, { state: "idle" });
  const [category, setCategory] = useState("SESSION");
  const [locale, setLocale] = useState("en");
  const [subject, setSubject] = useState("");
  const [details, setDetails] = useState("");
  const [reference, setReference] = useState("");

  return (
    <>
      <section className="drv-panel" style={{ marginTop: "1rem" }} aria-labelledby="complaint-intake">
        <h2 id="complaint-intake">Complaint intake</h2>
        {submission.state === "ready" ? (
          <p>Save your complaint reference to check its status later.</p>
        ) : (
          <form action={submit}>
            <fieldset disabled={isSubmitting} style={{ border: 0, padding: 0, display: "grid", gap: "0.65rem" }}>
              <legend>Submit a complaint</legend>
              <input type="hidden" name="idempotencyKey" value={submissionKey} />
              <label htmlFor="complaint-category">Category</label>
              <select className="drv-input" id="complaint-category" name="category" value={category} onChange={event => setCategory(event.target.value)}>
                <option value="SESSION">Charging session</option>
                <option value="BILLING">Billing</option>
                <option value="HARDWARE">Charger equipment</option>
                <option value="OTHER">Other</option>
              </select>
              <label htmlFor="complaint-locale">Complaint language</label>
              <select className="drv-input" id="complaint-locale" name="locale" value={locale} onChange={event => setLocale(event.target.value)}>
                <option value="en">English</option>
                <option value="si" lang="si">සිංහල</option>
                <option value="ta" lang="ta">தமிழ்</option>
              </select>
              <label htmlFor="complaint-subject">Subject</label>
              <input className="drv-input" id="complaint-subject" name="subject" maxLength={160} required value={subject} onChange={event => setSubject(event.target.value)} />
              <label htmlFor="complaint-details">Description</label>
              <textarea className="drv-input" id="complaint-details" name="details" rows={5} maxLength={2000} required value={details} onChange={event => setDetails(event.target.value)} />
              <button className="drv-button" type="submit">Submit complaint</button>
            </fieldset>
          </form>
        )}
        <ComplaintFeedback result={submission} pending={isSubmitting} loading="Submitting complaint…" />
        {submission.state === "ready" ? <a href="/support">Start another complaint</a> : null}
      </section>

      <section className="drv-panel" style={{ marginTop: "1rem" }} aria-labelledby="complaint-lookup">
        <h2 id="complaint-lookup">Check a complaint</h2>
        <form action={find}>
          <fieldset disabled={isFinding} style={{ border: 0, padding: 0, display: "grid", gap: "0.65rem" }}>
            <legend>Find your complaint status</legend>
            <label htmlFor="complaint-reference">Complaint reference</label>
            <input className="drv-input" id="complaint-reference" name="referenceCode" required maxLength={33} value={reference} onChange={event => setReference(event.target.value)} />
            <button className="drv-button" type="submit">Check status</button>
          </fieldset>
        </form>
        <ComplaintFeedback result={lookup} pending={isFinding} loading="Checking complaint status…" />
      </section>
    </>
  );
}
