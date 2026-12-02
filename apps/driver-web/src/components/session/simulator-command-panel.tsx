"use client";

import { useId, useState, useTransition } from "react";
import {
  evaluateDriverStartAction,
  evaluateDriverStopAction,
} from "@/lib/driver-command-actions";
import type {
  DriverCommandChromeModel,
  DriverCommandPresentation,
} from "@/lib/driver-command-model";

export type SimulatorCommandPanelProps = {
  organizationId: string;
  chrome: DriverCommandChromeModel;
};

function newIdempotencyKey(prefix: string): string {
  if (typeof crypto !== "undefined" && typeof crypto.randomUUID === "function") {
    return `${prefix}-${crypto.randomUUID()}`;
  }
  return `${prefix}-${Date.now()}-${Math.random().toString(16).slice(2)}`;
}

export function SimulatorCommandPanel({
  organizationId,
  chrome,
}: SimulatorCommandPanelProps) {
  const formId = useId();
  const [pending, startTransition] = useTransition();
  const [stationId, setStationId] = useState(chrome.defaults.stationId);
  const [evseId, setEvseId] = useState(String(chrome.defaults.evseId));
  const [ownedSessionTransactionId, setOwnedSessionTransactionId] = useState(
    chrome.defaults.ownedSessionTransactionId,
  );
  const [result, setResult] = useState<DriverCommandPresentation | null>(null);

  const runStart = () => {
    setResult(null);
    startTransition(async () => {
      const presentation = await evaluateDriverStartAction({
        organizationId,
        stationId,
        evseId: Number.parseInt(evseId, 10),
        idempotencyKey: newIdempotencyKey("start"),
      });
      setResult(presentation);
    });
  };

  const runStop = () => {
    setResult(null);
    startTransition(async () => {
      const presentation = await evaluateDriverStopAction({
        organizationId,
        stationId,
        ownedSessionTransactionId,
        idempotencyKey: newIdempotencyKey("stop"),
      });
      setResult(presentation);
    });
  };

  return (
    <section
      className="drv-panel"
      style={{ marginTop: "1rem" }}
      aria-label="Remote start stop evaluate"
    >
      <h2 style={{ margin: "0 0 0.5rem", fontSize: "1rem" }}>{chrome.title}</h2>
      <p className="drv-muted" style={{ margin: "0 0 0.75rem" }}>
        {chrome.evaluateHint} Live actions allowed: {String(chrome.liveActionsAllowed)}.
        May submit live: {String(chrome.maySubmitLive)}.
      </p>

      <div
        style={{
          display: "grid",
          gap: "0.65rem",
          gridTemplateColumns: "repeat(auto-fit, minmax(12rem, 1fr))",
        }}
      >
        <label htmlFor={`${formId}-station`}>
          <span className="drv-muted">Station ID</span>
          <input
            id={`${formId}-station`}
            className="drv-input"
            value={stationId}
            onChange={event => setStationId(event.target.value)}
            autoComplete="off"
          />
        </label>
        <label htmlFor={`${formId}-evse`}>
          <span className="drv-muted">EVSE ID (start)</span>
          <input
            id={`${formId}-evse`}
            className="drv-input"
            inputMode="numeric"
            value={evseId}
            onChange={event => setEvseId(event.target.value)}
            autoComplete="off"
          />
        </label>
        <label htmlFor={`${formId}-tx`} style={{ gridColumn: "1 / -1" }}>
          <span className="drv-muted">Owned session transaction ID (stop)</span>
          <input
            id={`${formId}-tx`}
            className="drv-input"
            value={ownedSessionTransactionId}
            onChange={event => setOwnedSessionTransactionId(event.target.value)}
            autoComplete="off"
          />
        </label>
      </div>

      <div className="drv-download-actions" style={{ marginTop: "0.75rem" }}>
        <button
          type="button"
          className="drv-button"
          disabled={pending || !organizationId}
          onClick={runStart}
        >
          {pending ? "Evaluating…" : "Evaluate start (sandbox path)"}
        </button>
        <button
          type="button"
          className="drv-button drv-button-secondary"
          disabled={pending || !organizationId}
          onClick={runStop}
        >
          {pending ? "Evaluating…" : "Evaluate stop (sandbox path)"}
        </button>
      </div>

      {result ? (
        <div
          className="drv-alert"
          style={{ marginTop: "0.75rem" }}
          role="status"
          data-tone={result.statusTone}
        >
          <strong>{result.headline}</strong>
          <p className="drv-muted" style={{ margin: "0.35rem 0 0" }}>
            Disposition {result.disposition} · dispatchMode {result.dispatchMode} · action{" "}
            {result.action}
          </p>
          <p className="drv-muted" style={{ margin: "0.35rem 0 0" }}>
            mayObserveAsLive={String(result.mayObserveAsLive)} · mayObserveAsSimulator=
            {String(result.mayObserveAsSimulator)}
            {result.commandId ? ` · commandId ${result.commandId}` : ""}
          </p>
          <p className="drv-muted" style={{ margin: "0.35rem 0 0" }}>
            {result.detail}
          </p>
        </div>
      ) : null}
    </section>
  );
}
