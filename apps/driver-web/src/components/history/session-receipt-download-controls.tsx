"use client";

import { useState, useTransition } from "react";
import { downloadSessionReceiptAction } from "@/lib/session-receipt-download-actions";

export type SessionReceiptDownloadControlsProps = {
  organizationId: string;
  receiptId: string | null;
  receiptNumber: string | null;
  missingReceipt: boolean;
  canDownload: boolean;
  withholdReason: string | null;
};

function triggerBrowserDownload(fileName: string, mimeType: string, body: string) {
  const blob = new Blob([body], { type: mimeType });
  const url = URL.createObjectURL(blob);
  const anchor = document.createElement("a");
  anchor.href = url;
  anchor.download = fileName;
  anchor.rel = "noopener";
  document.body.appendChild(anchor);
  anchor.click();
  anchor.remove();
  URL.revokeObjectURL(url);
}

export function SessionReceiptDownloadControls({
  organizationId,
  receiptId,
  receiptNumber,
  missingReceipt,
  canDownload,
  withholdReason,
}: SessionReceiptDownloadControlsProps) {
  const [pending, startTransition] = useTransition();
  const [message, setMessage] = useState<string | null>(null);

  if (missingReceipt || !receiptId) {
    return (
      <p className="drv-muted" style={{ margin: "0.5rem 0 0" }} role="status">
        Receipt missing — download unavailable. Totals are never invented.
      </p>
    );
  }

  if (!canDownload) {
    return (
      <p className="drv-muted" style={{ margin: "0.5rem 0 0" }} role="status">
        {withholdReason ??
          "Receipt download withheld while licensed payment capture stays DISABLED."}
      </p>
    );
  }

  const runDownload = (format: "json" | "text") => {
    setMessage(null);
    startTransition(async () => {
      const result = await downloadSessionReceiptAction({
        organizationId,
        receiptId,
        format,
      });
      if (!result.ok) {
        setMessage(result.message);
        return;
      }
      triggerBrowserDownload(result.fileName, result.mimeType, result.body);
      setMessage(
        result.label === "unsettled-estimate-record"
          ? `${receiptNumber ?? receiptId}: estimate record downloaded — not a paid invoice.`
          : `${receiptNumber ?? receiptId}: session receipt downloaded. Capture remains DISABLED.`,
      );
    });
  };

  return (
    <div className="drv-download" style={{ marginTop: "0.65rem" }}>
      <p className="drv-muted" style={{ margin: "0 0 0.45rem" }}>
        Download session receipt {receiptNumber ?? receiptId}. UNSETTLED/PENDING stay
        estimate records — not a paid invoice.
      </p>
      <div className="drv-download-actions">
        <button
          type="button"
          className="drv-button"
          disabled={pending}
          onClick={() => runDownload("json")}
        >
          {pending ? "Preparing…" : "Download JSON"}
        </button>
        <button
          type="button"
          className="drv-button drv-button-secondary"
          disabled={pending}
          onClick={() => runDownload("text")}
        >
          {pending ? "Preparing…" : "Download text"}
        </button>
      </div>
      {message ? (
        <p className="drv-muted" style={{ margin: "0.45rem 0 0" }} role="status">
          {message}
        </p>
      ) : null}
    </div>
  );
}
