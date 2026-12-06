package com.voltgrid.station.domain.security;

import org.junit.jupiter.api.Test;

import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * ENG-202-08 lock: Station Role → Permission matrix matches {@link RolePermissions}.
 * Task aliases OWNER/ADMIN/HOST map to ORG_OWNER/ORG_ADMIN/SITE_HOST; DRIVER and FLEET
 * are not organization membership roles (see evidence).
 */
class RolePermissionMatrixTests {

    private static final Map<Role, Set<Permission>> EXPECTED = expectedMatrix();

    @Test
    void everyRoleHasAnExplicitPermissionSet() {
        assertThat(EXPECTED.keySet()).containsExactlyInAnyOrder(Role.values());
    }

    @Test
    void platformAdminReceivesEveryPermission() {
        assertThat(RolePermissions.getPermissions(Role.PLATFORM_ADMIN))
                .containsExactlyInAnyOrder(Permission.values());
    }

    @Test
    void rolePermissionMatrixMatchesCanonicalAssignments() {
        for (Role role : Role.values()) {
            assertThat(RolePermissions.getPermissions(role))
                    .as("permissions for %s", role)
                    .containsExactlyInAnyOrderElementsOf(EXPECTED.get(role));
        }
    }

    @Test
    void unknownNullInputsDeny() {
        assertThat(RolePermissions.hasPermission(null, Permission.ORG_READ)).isFalse();
        assertThat(RolePermissions.hasPermission(Role.OPERATOR, null)).isFalse();
        assertThat(RolePermissions.getPermissions(null)).isEmpty();
    }

    @Test
    void siteHostRemainsReadOnlyWithoutCommandsOrFinance() {
        assertThat(RolePermissions.hasPermission(Role.SITE_HOST, Permission.STATION_COMMAND)).isFalse();
        assertThat(RolePermissions.hasPermission(Role.SITE_HOST, Permission.DRIVER_COMMAND)).isFalse();
        assertThat(RolePermissions.hasPermission(Role.SITE_HOST, Permission.LEDGER_WRITE)).isFalse();
        assertThat(RolePermissions.hasPermission(Role.SITE_HOST, Permission.MEMBER_MANAGE)).isFalse();
        assertThat(RolePermissions.hasPermission(Role.SITE_HOST, Permission.SITE_READ)).isTrue();
    }

    private static Map<Role, Set<Permission>> expectedMatrix() {
        Map<Role, Set<Permission>> matrix = new EnumMap<>(Role.class);
        matrix.put(Role.PLATFORM_ADMIN, EnumSet.allOf(Permission.class));
        matrix.put(Role.ORG_OWNER, EnumSet.of(
                Permission.ORG_READ, Permission.ORG_MANAGE,
                Permission.MEMBER_READ, Permission.MEMBER_MANAGE,
                Permission.SITE_READ, Permission.SITE_MANAGE,
                Permission.STATION_READ, Permission.STATION_REGISTER, Permission.STATION_MANAGE,
                Permission.STATION_COMMAND, Permission.DRIVER_COMMAND,
                Permission.CREDENTIAL_PROVISION, Permission.CREDENTIAL_ROTATE, Permission.CREDENTIAL_REVOKE,
                Permission.TOKEN_MANAGE,
                Permission.SESSION_READ, Permission.METER_READ, Permission.INTEGRITY_READ,
                Permission.TARIFF_READ, Permission.TARIFF_MANAGE,
                Permission.RECEIPT_READ, Permission.RECEIPT_ISSUE,
                Permission.LEDGER_READ, Permission.LEDGER_WRITE,
                Permission.REFUND_MANAGE, Permission.RECONCILE_MANAGE,
                Permission.AUDIT_READ
        ));
        matrix.put(Role.ORG_ADMIN, EnumSet.of(
                Permission.ORG_READ,
                Permission.MEMBER_READ,
                Permission.SITE_READ, Permission.SITE_MANAGE,
                Permission.STATION_READ, Permission.STATION_REGISTER, Permission.STATION_MANAGE,
                Permission.STATION_COMMAND, Permission.DRIVER_COMMAND,
                Permission.CREDENTIAL_PROVISION, Permission.CREDENTIAL_ROTATE, Permission.CREDENTIAL_REVOKE,
                Permission.TOKEN_MANAGE,
                Permission.SESSION_READ, Permission.METER_READ, Permission.INTEGRITY_READ,
                Permission.TARIFF_READ, Permission.TARIFF_MANAGE,
                Permission.RECEIPT_READ, Permission.RECEIPT_ISSUE,
                Permission.LEDGER_READ, Permission.LEDGER_WRITE,
                Permission.REFUND_MANAGE, Permission.RECONCILE_MANAGE,
                Permission.AUDIT_READ
        ));
        matrix.put(Role.OPERATOR, EnumSet.of(
                Permission.ORG_READ, Permission.SITE_READ, Permission.STATION_READ,
                Permission.DRIVER_COMMAND,
                Permission.SESSION_READ, Permission.METER_READ, Permission.INTEGRITY_READ,
                Permission.TARIFF_READ, Permission.RECEIPT_READ
        ));
        matrix.put(Role.TECHNICIAN, EnumSet.of(
                Permission.ORG_READ, Permission.SITE_READ,
                Permission.STATION_READ, Permission.STATION_MANAGE,
                Permission.STATION_COMMAND, Permission.DRIVER_COMMAND,
                Permission.METER_READ, Permission.INTEGRITY_READ
        ));
        matrix.put(Role.SUPPORT, EnumSet.of(
                Permission.ORG_READ, Permission.SITE_READ, Permission.STATION_READ,
                Permission.DRIVER_COMMAND,
                Permission.SESSION_READ, Permission.TARIFF_READ, Permission.RECEIPT_READ,
                Permission.LEDGER_READ
        ));
        matrix.put(Role.FINANCE, EnumSet.of(
                Permission.ORG_READ, Permission.SITE_READ, Permission.STATION_READ,
                Permission.DRIVER_COMMAND,
                Permission.SESSION_READ, Permission.METER_READ, Permission.INTEGRITY_READ,
                Permission.TARIFF_READ, Permission.TARIFF_MANAGE,
                Permission.RECEIPT_READ, Permission.RECEIPT_ISSUE,
                Permission.LEDGER_READ, Permission.LEDGER_WRITE,
                Permission.REFUND_MANAGE, Permission.RECONCILE_MANAGE
        ));
        matrix.put(Role.SITE_HOST, EnumSet.of(
                Permission.ORG_READ, Permission.SITE_READ, Permission.STATION_READ,
                Permission.SESSION_READ, Permission.METER_READ, Permission.TARIFF_READ,
                Permission.RECEIPT_READ
        ));
        return matrix;
    }
}
