import { getAuthHeaders } from "./auth";
import { isCollectionCursor, readPageInfo, type PageInfo } from "./collection-pagination";

type PageResult =
  | { state: "live"; organizationId: string; data: Record<string, unknown>; rows: unknown[]; limited: boolean; nextCursor: string | null }
  | { state: "missing-organization" | "missing-endpoint" | "invalid-link" | "pagination-unavailable" | "unavailable" };

type CollectionQuery = {
  query: string;
  legacyQuery: string;
  first?: number;
  legacyFirst?: number;
  field: string;
  legacyField: string;
  missingKeyCode: string;
  invalidCursorMessage: string;
};

type ResponseBody = {
  data?: Record<string, unknown>;
  errors?: { message?: string; extensions?: { code?: string; classification?: string } }[];
};

/** Reads the bounded connection, with legacy compatibility only on the first page. */
export async function loadOperationsCollectionPage(
  collection: CollectionQuery,
  organizationId: string | null | undefined,
  after?: string | string[],
): Promise<PageResult> {
  const org = organizationId?.trim();
  if (!org) return { state: "missing-organization" };
  const endpoint = process.env.OPERATIONS_GRAPHQL_URL;
  if (!endpoint) return { state: "missing-endpoint" };
  if (after !== undefined && !isCollectionCursor(after)) return { state: "invalid-link" };

  try {
    const headers = { "Content-Type": "application/json", ...(await getAuthHeaders()) };
    const request = async (query: string, variables: Record<string, string | number | null | undefined>): Promise<ResponseBody> => {
      const response = await fetch(endpoint, {
        method: "POST",
        headers,
        body: JSON.stringify({ query, variables }),
        cache: "no-store",
        redirect: "error",
        signal: AbortSignal.timeout(5000),
      });
      if (!response.ok) throw new Error("Operations request failed");
      return response.json();
    };

    let payload = await request(collection.query, { organizationId: org, after: after ?? null, first: collection.first });
    let limited = false;
    if (payload.errors?.length) {
      const unavailable = payload.errors.every(error =>
        error.extensions?.code === collection.missingKeyCode ||
        (error.extensions?.classification === "ValidationError" &&
          error.message?.includes(`FieldUndefined@[${collection.field}]`))
      );
      if (unavailable && after === undefined) {
        payload = await request(collection.legacyQuery, { organizationId: org, first: collection.legacyFirst });
        limited = true;
      } else if (unavailable) {
        return { state: "pagination-unavailable" };
      } else if (after && payload.errors.every(error =>
        error.extensions?.code === "BAD_REQUEST" && error.message === collection.invalidCursorMessage
      )) {
        return { state: "invalid-link" };
      }
    }

    if (payload.errors?.length || !payload.data) return { state: "unavailable" };
    const connection = payload.data[collection.field] as { nodes?: unknown; pageInfo?: PageInfo } | undefined;
    const rows = limited ? payload.data[collection.legacyField] : connection?.nodes;
    const limit = limited ? collection.legacyFirst ?? 50 : collection.first ?? 20;
    if (!Array.isArray(rows) || rows.length > limit) return { state: "unavailable" };
    const page = limited ? { nextCursor: null } : readPageInfo(connection?.pageInfo, rows.length, after);
    if (!page) return { state: "unavailable" };
    return { state: "live", organizationId: org, data: payload.data, rows, limited, nextCursor: page.nextCursor };
  } catch {
    return { state: "unavailable" };
  }
}
