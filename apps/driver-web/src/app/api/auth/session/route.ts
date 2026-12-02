import { NextResponse } from "next/server";
import { getSession, PRIVATE_HEADERS } from "@/lib/auth";

export async function GET() {
  const session = await getSession();
  return NextResponse.json(
    {
      authenticated: session.isAuthenticated,
      user: session.user
        ? {
            userId: session.user.userId,
            email: session.user.email,
            name: session.user.name,
            activeOrganizationId: session.user.activeOrganizationId,
          }
        : null,
    },
    { headers: PRIVATE_HEADERS },
  );
}
