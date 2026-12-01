package com.voltgrid.authorization.domain.pnc;

/** INT-04 sandbox certificate lifecycle statuses. */
public enum PlugAndChargeCertificateStatus {
    PENDING_VERIFICATION,
    VERIFIED_SANDBOX,
    REJECTED,
    EXPIRED,
    REVOKED,
    ROTATED,
    SUPERSEDED
}
