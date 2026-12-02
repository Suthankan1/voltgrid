"use client";

import Link from "next/link";
import { useSyncExternalStore } from "react";
import { isTicketCursor, ticketPageHref } from "@/lib/ticket-pagination";

const linkStyle = "inline-flex min-h-11 items-center rounded-[var(--vg-radius-md)] border border-[color:var(--vg-border-control)] px-4 py-2 text-sm font-semibold hover:bg-[color:var(--vg-surface-subtle)] focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-[color:var(--vg-focus)]";
const subscribe = () => () => {};
const serverPrevious = () => null;

export function TicketPagination({ organizationId, current, previous, next, restartOnly }: {
  organizationId: string;
  current: string | null;
  previous: string | null;
  next: string | null;
  restartOnly: boolean;
}) {
  // Only the immediate predecessor travels in the URL. For repeat backward navigation,
  // keep older predecessors in this tab. The API validates each cursor again on use.
  const storageKey = (cursor: string) => `vg:ticket-pages:${organizationId}:${cursor}`;
  const ancestor = useSyncExternalStore(subscribe, () => {
    try {
      const stored = previous && sessionStorage.getItem(storageKey(previous));
      return stored === "" || isTicketCursor(stored) ? stored : null;
    } catch {
      return null;
    }
  }, serverPrevious);

  function rememberPrevious() {
    if (current && previous !== null) {
      try { sessionStorage.setItem(storageKey(current), previous); } catch { /* Storage is optional. */ }
    }
  }

  return (
    <nav aria-label="Ticket pagination" className="mt-4 flex flex-wrap items-center gap-3">
      {(restartOnly || (current && previous !== "")) && (
        <Link className={linkStyle} href="/tickets">First page</Link>
      )}
      {!restartOnly && current && previous !== null && (
        <Link className={linkStyle} href={ticketPageHref(previous, ancestor)}>Previous page</Link>
      )}
      {next && (
        <Link className={linkStyle} href={ticketPageHref(next, current ?? "")} onNavigate={rememberPrevious}>Next page</Link>
      )}
    </nav>
  );
}
