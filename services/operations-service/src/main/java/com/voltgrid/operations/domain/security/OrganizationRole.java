package com.voltgrid.operations.domain.security;

/** Current tenant roles returned by Station's organization-access endpoint. */
public enum OrganizationRole {
    PLATFORM_ADMIN,
    ORG_OWNER,
    ORG_ADMIN,
    OPERATOR,
    TECHNICIAN,
    SUPPORT,
    FINANCE,
    SITE_HOST
}
