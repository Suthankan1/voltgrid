"use client";

import { useActionState, useEffect, useRef } from "react";
import { createDriverQuote } from "@/lib/driver-quote-actions";

export function QuoteForm({ stationId, evseId }: { stationId: string; evseId: string }) {
  const [state, action, pending] = useActionState(createDriverQuote, { state: "idle" });
  const feedback = useRef<HTMLDivElement>(null);

  useEffect(() => {
    if (!pending && state.state !== "idle") feedback.current?.focus();
  }, [pending, state]);

  return (
    <>
      <form action={action} className="drv-panel">
        <fieldset disabled={pending} style={{ border: 0, padding: 0, display: "grid", gap: "0.75rem" }}>
          <legend>Estimate usage</legend>
          <label htmlFor="quote-charger">Charger ID</label>
          <input name="stationId" id="quote-charger" className="drv-input" maxLength={255} defaultValue={stationId} required />
          <label htmlFor="quote-evse">EVSE ID</label>
          <input name="evseId" id="quote-evse" className="drv-input" type="number" min="1" max="2147483647" defaultValue={evseId} required />
          <label htmlFor="quote-energy">Estimated energy (kWh)</label>
          <input name="energyKwh" id="quote-energy" className="drv-input" type="number" min="0.01" step="0.01" max="1000" required />
          <label htmlFor="quote-duration">Estimated duration (minutes)</label>
          <input name="durationMinutes" id="quote-duration" className="drv-input" type="number" min="0.1" step="0.1" max="1440" required />
          <button type="submit" className="drv-button">{pending ? "Calculating…" : "Calculate estimate"}</button>
        </fieldset>
      </form>
      <div ref={feedback} tabIndex={-1} role="status" aria-busy={pending} style={{ marginTop: "1rem" }}>
        {pending ? "Calculating tariff estimate." : state.state === "unavailable" ? state.message : null}
        {!pending && state.state === "estimate" ? (
          <div className="drv-panel">
            <h2>Estimated total LKR {state.totalLkr.toFixed(2)}</h2>
            <p>Tariff version {state.tariffVersionId}</p>
            <p>Quote reference {state.quoteId}</p>
          </div>
        ) : null}
      </div>
    </>
  );
}
