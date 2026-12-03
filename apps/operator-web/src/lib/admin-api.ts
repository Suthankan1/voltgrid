import { getAuthHeaders, getMutationAuthHeaders } from "./auth";

export interface OrganizationRecord {
  id: string;
  name: string;
  status: string;
  createdAt: string;
  updatedAt: string;
}

export interface SiteRecord {
  id: string;
  organizationId: string;
  name: string;
  status: string;
  createdAt: string;
}

export interface MemberRecord {
  id: string;
  organizationId: string;
  userId: string;
  userEmail: string;
  role: string;
  status: string;
  createdAt: string;
  updatedAt: string;
}

export interface AuditEventRecord {
  id: string;
  organizationId: string | null;
  eventType: string;
  actorId: string;
  actorType: string;
  resourceType: string;
  resourceId: string;
  action: string;
  outcome: string;
  correlationId: string | null;
  metadata: string | null;
  createdAt: string;
}

export interface AuditEventPageRecord {
  content: AuditEventRecord[];
  totalElements: number;
  totalPages: number;
  number: number;
  size: number;
}

export interface StationCredentialRecord {
  credentialId: string;
  stationId: string;
  credentialType: string;
  status: string;
  createdAt: string;
}

async function executeGraphQl<T>(
  query: string,
  variables: Record<string, unknown> = {},
  authHeaders?: Record<string, string>,
): Promise<T> {
  const endpoint = process.env.STATION_GRAPHQL_URL;
  if (!endpoint) throw new Error("Station API is not configured.");

  const response = await fetch(endpoint, {
    method: "POST",
    headers: {
      "Content-Type": "application/json",
      ...(authHeaders ?? await getAuthHeaders()),
    },
    body: JSON.stringify({ query, variables }),
    cache: "no-store",
    redirect: "error",
    signal: AbortSignal.timeout(6000),
  });

  if (!response.ok) {
    throw new Error(`Station GraphQL returned HTTP ${response.status}`);
  }

  const payload = await response.json();
  if (payload.errors?.length) {
    throw new Error("The Station API rejected the request.");
  }

  return payload.data as T;
}

async function executeMutation<T>(query: string, variables: Record<string, unknown>): Promise<T> {
  const authHeaders = await getMutationAuthHeaders();
  if (!authHeaders) throw new Error("Operator action denied");
  return executeGraphQl<T>(query, variables, authHeaders);
}

function isDynamicServerError(error: unknown): boolean {
  return typeof error === "object" && error !== null && (error as { digest?: string }).digest === "DYNAMIC_SERVER_USAGE";
}

type ListedOrganization = Pick<OrganizationRecord, "id" | "name" | "status">;

const ORGANIZATION_PAGE_SIZE = 100;
const ORGANIZATION_LIST_LIMIT = 500; // Match Station's existing unpaginated response bound.

/** A null list means Station could not supply the caller's memberships. */
export async function getOrganizations(): Promise<ListedOrganization[] | null> {
  const listed = new Map<string, ListedOrganization>();
  try {
    for (let page = 0; page * ORGANIZATION_PAGE_SIZE < ORGANIZATION_LIST_LIMIT; page++) {
      const data = await executeGraphQl<{ organizations: ListedOrganization[] }>(`
        query GetOrganizations($page: Int!, $size: Int!) {
          organizations(page: $page, size: $size) {
            id
            name
            status
          }
        }
      `, { page, size: ORGANIZATION_PAGE_SIZE });
      const rows = data?.organizations;
      if (!Array.isArray(rows) || rows.length > ORGANIZATION_PAGE_SIZE || !rows.every(org =>
        typeof org?.id === "string" && org.id.trim()
        && typeof org.name === "string" && org.name.trim()
        && typeof org.status === "string" && org.status.trim()
      )) return null;
      for (const org of rows) listed.set(org.id, org);
      if (rows.length < ORGANIZATION_PAGE_SIZE) break;
    }
    return [...listed.values()];
  } catch (error) {
    if (isDynamicServerError(error)) throw error;
    return null;
  }
}

export async function getSites(organizationId: string): Promise<SiteRecord[] | null> {
  try {
    const data = await executeGraphQl<{ sites: SiteRecord[] }>(
      `
      query GetSites($organizationId: ID!) {
        sites(organizationId: $organizationId) {
          id
          organizationId
          name
          status
          createdAt
        }
      }
    `,
      { organizationId }
    );
    const rows = data?.sites;
    return Array.isArray(rows) && rows.every(row => row?.organizationId === organizationId)
      ? rows : null;
  } catch (error) {
    if (isDynamicServerError(error)) throw error;
    return null;
  }
}

export async function getOrganizationMembers(organizationId: string): Promise<MemberRecord[] | null> {
  try {
    const data = await executeGraphQl<{ organizationMembers: MemberRecord[] }>(
      `
      query GetMembers($organizationId: ID!) {
        organizationMembers(organizationId: $organizationId) {
          id
          organizationId
          userId
          userEmail
          role
          status
          createdAt
          updatedAt
        }
      }
    `,
      { organizationId }
    );
    const rows = data?.organizationMembers;
    return Array.isArray(rows) && rows.every(row => row?.organizationId === organizationId)
      ? rows : null;
  } catch (error) {
    if (isDynamicServerError(error)) throw error;
    return null;
  }
}

export async function getAdministrativeAuditEvents(
  organizationId: string,
  page = 0,
  size = 25
): Promise<AuditEventPageRecord | null> {
  try {
    const data = await executeGraphQl<{ administrativeAuditEvents: AuditEventPageRecord }>(
      `
      query GetAuditEvents($organizationId: ID!, $page: Int, $size: Int) {
        administrativeAuditEvents(organizationId: $organizationId, page: $page, size: $size) {
          content {
            id
            organizationId
            eventType
            actorId
            actorType
            resourceType
            resourceId
            action
            outcome
            correlationId
            metadata
            createdAt
          }
          totalElements
          totalPages
          number
          size
        }
      }
    `,
      { organizationId, page, size }
    );
    const result = data?.administrativeAuditEvents;
    if (!result || !Array.isArray(result.content) ||
        ![result.totalElements, result.totalPages, result.number, result.size]
          .every(value => Number.isInteger(value) && value >= 0) ||
        !result.content.every(row => row?.organizationId === organizationId &&
          typeof row.createdAt === "string" && Number.isFinite(Date.parse(row.createdAt)))) {
      return null;
    }
    return result;
  } catch (error) {
    if (isDynamicServerError(error)) throw error;
    return null;
  }
}

export async function createOrganizationAction(id: string, name: string): Promise<OrganizationRecord> {
  const data = await executeMutation<{ createOrganization: OrganizationRecord }>(
    `
    mutation CreateOrganization($input: CreateOrganizationInput!) {
      createOrganization(input: $input) {
        id
        name
        status
        createdAt
        updatedAt
      }
    }
  `,
    { input: { id, name } }
  );
  return data.createOrganization;
}

export async function createSiteAction(id: string, organizationId: string, name: string): Promise<SiteRecord> {
  const data = await executeMutation<{ createSite: SiteRecord }>(
    `
    mutation CreateSite($input: CreateSiteInput!) {
      createSite(input: $input) {
        id
        organizationId
        name
        status
        createdAt
      }
    }
  `,
    { input: { id, organizationId, name } }
  );
  return data.createSite;
}

export async function inviteMemberAction(
  organizationId: string,
  userId: string,
  userEmail: string,
  role: string
): Promise<MemberRecord> {
  const data = await executeMutation<{ inviteMember: MemberRecord }>(
    `
    mutation InviteMember($input: InviteMemberInput!) {
      inviteMember(input: $input) {
        id
        organizationId
        userId
        userEmail
        role
        status
        createdAt
        updatedAt
      }
    }
  `,
    { input: { organizationId, userId, userEmail, role } }
  );
  return data.inviteMember;
}

export async function updateMemberRoleAction(
  organizationId: string,
  userId: string,
  role: string
): Promise<MemberRecord> {
  const data = await executeMutation<{ updateMemberRole: MemberRecord }>(
    `
    mutation UpdateMemberRole($organizationId: ID!, $userId: String!, $role: String!) {
      updateMemberRole(organizationId: $organizationId, userId: $userId, role: $role) {
        id
        organizationId
        userId
        userEmail
        role
        status
        createdAt
        updatedAt
      }
    }
  `,
    { organizationId, userId, role }
  );
  return data.updateMemberRole;
}

export async function revokeMemberAction(organizationId: string, userId: string): Promise<boolean> {
  const data = await executeMutation<{ revokeMember: boolean }>(
    `
    mutation RevokeMember($organizationId: ID!, $userId: String!) {
      revokeMember(organizationId: $organizationId, userId: $userId)
    }
  `,
    { organizationId, userId }
  );
  return data.revokeMember;
}

export async function provisionStationCredentialAction(
  stationId: string,
  password: string
): Promise<StationCredentialRecord> {
  const data = await executeMutation<{ provisionStationCredential: StationCredentialRecord }>(
    `
    mutation ProvisionCredential($input: ProvisionCredentialInput!) {
      provisionStationCredential(input: $input) {
        credentialId
        stationId
        credentialType
        status
        createdAt
      }
    }
  `,
    { input: { stationId, password } }
  );
  return data.provisionStationCredential;
}

export async function rotateStationCredentialAction(
  stationId: string,
  newPassword: string
): Promise<StationCredentialRecord> {
  const data = await executeMutation<{ rotateStationCredential: StationCredentialRecord }>(
    `
    mutation RotateCredential($input: RotateCredentialInput!) {
      rotateStationCredential(input: $input) {
        credentialId
        stationId
        credentialType
        status
        createdAt
      }
    }
  `,
    { input: { stationId, newPassword } }
  );
  return data.rotateStationCredential;
}

export async function revokeStationCredentialAction(stationId: string): Promise<boolean> {
  const data = await executeMutation<{ revokeStationCredential: boolean }>(
    `
    mutation RevokeCredential($stationId: ID!) {
      revokeStationCredential(stationId: $stationId)
    }
  `,
    { stationId }
  );
  return data.revokeStationCredential;
}

export interface AuthorizationTokenRecord {
  tokenId: string;
  organizationId: string;
  tokenSuffix: string;
  status: string;
  displayLabel: string | null;
  assignedUserId: string | null;
  assignedVehicleId: string | null;
  expiresAt: string | null;
  revokedAt: string | null;
  createdAt: string | null;
}

export interface IssuedAuthorizationTokenRecord {
  tokenId: string;
  organizationId: string;
  tokenSuffix: string;
  keyVersion: string;
}

export async function getAuthorizationTokens(
  organizationId: string,
): Promise<AuthorizationTokenRecord[] | null> {
  try {
    const data = await executeGraphQl<{ authorizationTokens: AuthorizationTokenRecord[] }>(
      `
      query AuthorizationTokens($organizationId: ID!) {
        authorizationTokens(organizationId: $organizationId) {
          tokenId
          organizationId
          tokenSuffix
          status
          displayLabel
          assignedUserId
          assignedVehicleId
          expiresAt
          revokedAt
          createdAt
        }
      }
    `,
      { organizationId },
    );
    const rows = data?.authorizationTokens;
    return Array.isArray(rows) && rows.every(row => row?.organizationId === organizationId)
      ? rows : null;
  } catch (error) {
    if (isDynamicServerError(error)) throw error;
    return null;
  }
}

export async function issueAuthorizationTokenAction(input: {
  organizationId: string;
  idToken: string;
  displayLabel?: string;
  expiresAt?: string;
}): Promise<IssuedAuthorizationTokenRecord> {
  const data = await executeMutation<{ issueAuthorizationToken: IssuedAuthorizationTokenRecord }>(
    `
    mutation IssueAuthorizationToken($input: IssueAuthorizationTokenInput!) {
      issueAuthorizationToken(input: $input) {
        tokenId
        organizationId
        tokenSuffix
        keyVersion
      }
    }
  `,
    { input },
  );
  return data.issueAuthorizationToken;
}

export async function assignAuthorizationTokenAction(input: {
  organizationId: string;
  tokenId: string;
  assignedUserId?: string;
  assignedVehicleId?: string;
}): Promise<AuthorizationTokenRecord> {
  const data = await executeMutation<{ assignAuthorizationToken: AuthorizationTokenRecord }>(
    `
    mutation AssignAuthorizationToken($input: AssignAuthorizationTokenInput!) {
      assignAuthorizationToken(input: $input) {
        tokenId
        organizationId
        tokenSuffix
        status
        displayLabel
        assignedUserId
        assignedVehicleId
        expiresAt
        revokedAt
        createdAt
      }
    }
  `,
    { input },
  );
  return data.assignAuthorizationToken;
}

export async function revokeAuthorizationTokenAction(input: {
  organizationId: string;
  tokenId: string;
}): Promise<boolean> {
  const data = await executeMutation<{ revokeAuthorizationToken: boolean }>(
    `
    mutation RevokeAuthorizationToken($input: RevokeAuthorizationTokenInput!) {
      revokeAuthorizationToken(input: $input)
    }
  `,
    { input },
  );
  return data.revokeAuthorizationToken;
}
