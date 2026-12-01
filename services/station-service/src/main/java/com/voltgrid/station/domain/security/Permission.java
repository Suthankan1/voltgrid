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
    /** DRV-04 driver-path remote start/stop evaluation (fail-closed while live hardware DISABLED). */
    DRIVER_COMMAND("driver:command"),
    CREDENTIAL_PROVISION("credential:provision"),
    CREDENTIAL_ROTATE("credential:rotate"),
    CREDENTIAL_REVOKE("credential:revoke"),
    /** AUTH-01 RFID/token lifecycle (issue/assign/revoke/list); raw token never stored by Station. */
    TOKEN_MANAGE("token:manage"),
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
    /** PAY-06 read append-only financial ledger. */
    LEDGER_READ("ledger:read"),
    /** PAY-06 append balanced ledger pairs (no history rewrite). */
    LEDGER_WRITE("ledger:write"),
    /** PAY-06 local refund requests; provider payout stays disabled. */
    REFUND_MANAGE("refund:manage"),
    /** PAY-06 reconciliation discrepancy queue / webhook inbox. */
    RECONCILE_MANAGE("reconcile:manage"),
    AUDIT_READ("audit:read");

    private final String value;

    Permission(String value) {
        this.value = value;
    }

    public String getValue() {
        return value;
    }
}
