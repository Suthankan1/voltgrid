package com.voltgrid.station.domain.security;

public enum Role {
    PLATFORM_ADMIN,
    ORG_OWNER,
    ORG_ADMIN,
    OPERATOR,
    TECHNICIAN,
    SUPPORT,
    FINANCE,
    /** HOST-01 site-host; authorize assigned sites only (read-only pilot). */
    SITE_HOST
}
