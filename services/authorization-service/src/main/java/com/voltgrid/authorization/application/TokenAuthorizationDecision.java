package com.voltgrid.authorization.application;

public enum TokenAuthorizationDecision {
    ALLOWED,
    UNKNOWN_TOKEN,
    BLOCKED_TOKEN,
    EXPIRED_TOKEN,
    /** Token exists but belongs to a different organization (or unscoped legacy under tenant check). */
    FOREIGN_ORGANIZATION
}
