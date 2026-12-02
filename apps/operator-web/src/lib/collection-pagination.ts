// The BFF treats signed Operations cursors as opaque values.
export function isCollectionCursor(value: unknown): value is string {
  return typeof value === "string" && value.length <= 512 && /^[A-Za-z0-9_.-]+$/.test(value);
}

export const collections = {
  tickets: { path: "/tickets", history: "ticket-pages", label: "Ticket pagination" },
  risk: { path: "/risk", history: "risk-queue-pages", label: "Risk queue pagination" },
  sla: { path: "/sla", history: "sla-metric-pages", label: "SLA metric pagination" },
  maintenance: { path: "/maintenance", history: "maintenance-pages", label: "Maintenance alert pagination" },
  outbox: { path: "/admin/notifications", history: "outbox-pages", label: "Notification outbox pagination" },
} as const;

export type Collection = keyof typeof collections;

export function collectionPageHref(collection: Collection, after: string | null, from?: string | null): string {
  const path = collections[collection].path;
  if (!after) return path;
  const params = new URLSearchParams({ after });
  if (from != null) params.set("from", from);
  return `${path}?${params}`;
}

export type PageInfo = { hasNextPage?: unknown; endCursor?: unknown };

export function readPageInfo(info: PageInfo | undefined, rows: number, after?: string | string[]) {
  if (typeof info?.hasNextPage !== "boolean") return null;
  if (rows === 0) {
    return !info.hasNextPage && info.endCursor === null ? { nextCursor: null } : null;
  }
  if (!isCollectionCursor(info.endCursor) || info.endCursor === after) return null;
  return { nextCursor: info.hasNextPage ? info.endCursor : null };
}
