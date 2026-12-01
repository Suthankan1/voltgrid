package com.voltgrid.station.domain.security;

public enum Permission {
    ORG_READ("org:read"),
    ORG_MANAGE("org:manage"),
    MEMBER_READ("member:read"),
    MEMBER_MANAGE("member:manage"),
    SITE_READ("site:read"),
    SITE_MANAGE("site:manage"),
    STATION_READ("station:read"),
    STATION_REGISTER("station:register"),
    STATION_MANAGE("station:manage"),
    /** Product remote start/stop (OPS-01); capability-gated separately. */
    STATION_COMMAND("station:command"),
    CREDENTIAL_PROVISION("credential:provision"),
    CREDENTIAL_ROTATE("credential:rotate"),
    CREDENTIAL_REVOKE("credential:revoke"),
    SESSION_READ("session:read"),
    METER_READ("meter:read"),
    INTEGRITY_READ("integrity:read"),
    /** PAY-01 read quotes and tariff versions. */
    TARIFF_READ("tariff:read"),
    /** PAY-01 publish new tariff versions (immutable; no in-place rewrite). */
    TARIFF_MANAGE("tariff:manage"),
    /** PAY-05 read session receipts (not a paid-invoice claim by itself). */
    RECEIPT_READ("receipt:read"),
    /** PAY-05 issue immutable session receipts; payment capture stays separate. */
    RECEIPT_ISSUE("receipt:issue"),
    AUDIT_READ("audit:read");

    private final String value;

    Permission(String value) {
        this.value = value;
    }

    public String getValue() {
        return value;
    }
}
