// The BFF treats signed Operations cursors as opaque values.
export function isTicketCursor(value: unknown): value is string {
  return typeof value === "string" && value.length <= 512 && /^[A-Za-z0-9_.-]+$/.test(value);
}

export function ticketPageHref(after: string | null, from?: string | null): string {
  if (!after) return "/tickets";
  const params = new URLSearchParams({ after });
  if (from != null) params.set("from", from);
  return `/tickets?${params}`;
}
