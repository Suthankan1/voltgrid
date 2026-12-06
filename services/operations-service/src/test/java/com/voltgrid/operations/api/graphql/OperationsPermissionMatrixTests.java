package com.voltgrid.operations.api.graphql;

import com.voltgrid.operations.application.security.DeniedAuditClient;
import com.voltgrid.operations.domain.security.AuthenticatedUser;
import com.voltgrid.operations.domain.security.OrganizationRole;
import org.junit.jupiter.api.Test;

import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;

/**
 * ENG-202-08 lock: OperationsPermission → OrganizationRole grants, including the
 * implicit PLATFORM_ADMIN / ORG_OWNER / ORG_ADMIN elevation in {@link OperationsPermission#require}.
 */
class OperationsPermissionMatrixTests {

    private static final DeniedAuditClient AUDIT = mock(DeniedAuditClient.class);

    private static final Map<OperationsPermission, Set<OrganizationRole>> EXPECTED = Map.ofEntries(
            entry(OperationsPermission.STATION_STATUS_READ, OrganizationRole.OPERATOR, OrganizationRole.TECHNICIAN, OrganizationRole.SUPPORT, OrganizationRole.FINANCE),
            entry(OperationsPermission.TICKET_READ, OrganizationRole.OPERATOR, OrganizationRole.TECHNICIAN, OrganizationRole.SUPPORT),
            entry(OperationsPermission.TICKET_MANAGE, OrganizationRole.OPERATOR, OrganizationRole.TECHNICIAN, OrganizationRole.SUPPORT),
            entry(OperationsPermission.COMPLAINT_SUPPORT, OrganizationRole.OPERATOR, OrganizationRole.SUPPORT),
            entry(OperationsPermission.NOTIFICATION_READ, OrganizationRole.OPERATOR, OrganizationRole.SUPPORT),
            entry(OperationsPermission.NOTIFICATION_MANAGE, OrganizationRole.SUPPORT),
            entry(OperationsPermission.FRAUD_READ, OrganizationRole.FINANCE),
            entry(OperationsPermission.FRAUD_REVIEW, OrganizationRole.FINANCE),
            entry(OperationsPermission.FRAUD_RULE_MANAGE),
            entry(OperationsPermission.MAINTENANCE_READ, OrganizationRole.OPERATOR, OrganizationRole.TECHNICIAN),
            entry(OperationsPermission.MAINTENANCE_MANAGE, OrganizationRole.TECHNICIAN),
            entry(OperationsPermission.SLA_READ, OrganizationRole.OPERATOR, OrganizationRole.TECHNICIAN, OrganizationRole.SUPPORT, OrganizationRole.FINANCE),
            entry(OperationsPermission.SLA_MANAGE, OrganizationRole.OPERATOR)
    );

    @Test
    void everyOperationsPermissionIsMapped() {
        assertThat(EXPECTED.keySet()).containsExactlyInAnyOrder(OperationsPermission.values());
    }

    @Test
    void elevatedRolesPassEveryPermission() {
        for (OrganizationRole elevated : Set.of(
                OrganizationRole.PLATFORM_ADMIN, OrganizationRole.ORG_OWNER, OrganizationRole.ORG_ADMIN)) {
            for (OperationsPermission permission : OperationsPermission.values()) {
                assertThatCode(() -> permission.require(user(elevated), AUDIT))
                        .as("%s → %s", elevated, permission)
                        .doesNotThrowAnyException();
            }
        }
    }

    @Test
    void explicitRoleGrantsAndDenialsMatchMatrix() {
        for (OperationsPermission permission : OperationsPermission.values()) {
            Set<OrganizationRole> allowed = EXPECTED.get(permission);
            for (OrganizationRole role : OrganizationRole.values()) {
                boolean elevated = role == OrganizationRole.PLATFORM_ADMIN
                        || role == OrganizationRole.ORG_OWNER
                        || role == OrganizationRole.ORG_ADMIN;
                boolean expectAllow = elevated || allowed.contains(role);
                AuthenticatedUser user = user(role);
                if (expectAllow) {
                    assertThatCode(() -> permission.require(user, AUDIT))
                            .as("allow %s → %s", role, permission)
                            .doesNotThrowAnyException();
                } else {
                    assertThatThrownBy(() -> permission.require(user, AUDIT))
                            .as("deny %s → %s", role, permission)
                            .isInstanceOf(OperationsPermission.Denied.class);
                }
            }
        }
    }

    @Test
    void siteHostIsDeniedOperationsCapabilitiesWithoutElevation() {
        for (OperationsPermission permission : OperationsPermission.values()) {
            assertThatThrownBy(() -> permission.require(user(OrganizationRole.SITE_HOST), AUDIT))
                    .as("SITE_HOST denied %s", permission)
                    .isInstanceOf(OperationsPermission.Denied.class);
        }
    }

    private static AuthenticatedUser user(OrganizationRole role) {
        return new AuthenticatedUser("matrix-user", "matrix@example.test", role, "org-matrix");
    }

    private static Map.Entry<OperationsPermission, Set<OrganizationRole>> entry(
            OperationsPermission permission, OrganizationRole... roles) {
        if (roles.length == 0) {
            return Map.entry(permission, EnumSet.noneOf(OrganizationRole.class));
        }
        return Map.entry(permission, EnumSet.copyOf(Set.of(roles)));
    }
}
