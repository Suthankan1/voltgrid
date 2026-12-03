import { NextRequest, NextResponse } from "next/server";
import {
  getBrowserSessionRecord,
  organizationAccess,
  PRIVATE_HEADERS,
  resolveActiveSession,
  sameAuthUser,
  sameOrigin,
  SESSION_COOKIE_NAME,
  sessionRefreshInFlight,
  sessions,
  switchSharedOrganization,
} from "@/lib/auth";

export async function POST(request: NextRequest) {
  if (!sameOrigin(request)) return new NextResponse(null, { status: 403, headers: PRIVATE_HEADERS });
  const id = request.cookies.get(SESSION_COOKIE_NAME)?.value;
  const { token } = await resolveActiveSession(id);
  const session = id && await getBrowserSessionRecord(id).catch(() => undefined);
  if (!token || !id || !session) return new NextResponse(null, { status: 401, headers: PRIVATE_HEADERS });
  const previousUser = session.user;

  const body = await request.json().catch(() => null);
  if (typeof body?.organizationId !== "string" || !body.organizationId.trim()) {
    return new NextResponse(null, { status: 400, headers: PRIVATE_HEADERS });
  }

  try {
    const shared = await switchSharedOrganization(id, token, session, body.organizationId);
    if (shared) {
      return shared.status === 200
        ? NextResponse.json({ activeOrganizationId: shared.organizationId }, { headers: PRIVATE_HEADERS })
        : new NextResponse(null, { status: shared.status, headers: PRIVATE_HEADERS });
    }
    const access = await organizationAccess(token, body.organizationId, true);
    if (!access) return new NextResponse(null, { status: 403, headers: PRIVATE_HEADERS });
    const current = sessions.get(id);
    if (!current || current.token !== session.token || current.tokenExpiresAt <= Date.now()) {
      return new NextResponse(null, { status: 401, headers: PRIVATE_HEADERS });
    }
    if (
      sessionRefreshInFlight(id)
      || current.token !== token
      || !sameAuthUser(current.user, previousUser)
    ) {
      return new NextResponse(null, { status: 409, headers: PRIVATE_HEADERS });
    }

    current.user = {
      ...current.user,
      activeOrganizationId: access.organizationId,
      roles: [access.role],
    };
    if (!sessions.save(id, current)) {
      return new NextResponse(null, { status: 401, headers: PRIVATE_HEADERS });
    }
    return NextResponse.json({ activeOrganizationId: access.organizationId }, { headers: PRIVATE_HEADERS });
  } catch {
    return new NextResponse(null, { status: 503, headers: PRIVATE_HEADERS });
  }
}
