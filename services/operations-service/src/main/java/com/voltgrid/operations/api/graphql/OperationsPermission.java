package com.voltgrid.operations.api.graphql;

import com.voltgrid.operations.api.security.BearerTokenContext;
import com.voltgrid.operations.application.security.DeniedAuditClient;
import com.voltgrid.operations.domain.security.AuthenticatedUser;
import com.voltgrid.operations.domain.security.OrganizationRole;

import java.util.Set;

import static com.voltgrid.operations.domain.security.OrganizationRole.*;

enum OperationsPermission {
    STATION_STATUS_READ(OPERATOR, TECHNICIAN, SUPPORT, FINANCE),
    TICKET_READ(OPERATOR, TECHNICIAN, SUPPORT),
    TICKET_MANAGE(OPERATOR, TECHNICIAN, SUPPORT),
    COMPLAINT_SUPPORT(OPERATOR, SUPPORT),
    NOTIFICATION_READ(OPERATOR, SUPPORT),
    NOTIFICATION_MANAGE(SUPPORT),
    FRAUD_READ(FINANCE),
    FRAUD_REVIEW(FINANCE),
    FRAUD_RULE_MANAGE(),
    MAINTENANCE_READ(OPERATOR, TECHNICIAN),
    MAINTENANCE_MANAGE(TECHNICIAN),
    SLA_READ(OPERATOR, TECHNICIAN, SUPPORT, FINANCE),
    SLA_MANAGE(OPERATOR);

    private final Set<OrganizationRole> roles;

    OperationsPermission(OrganizationRole... roles) {
        this.roles = Set.of(roles);
    }

    void require(AuthenticatedUser user, DeniedAuditClient deniedAuditClient) {
        var role = user.role();
        if (role == PLATFORM_ADMIN || role == ORG_OWNER || role == ORG_ADMIN
                || (role != null && roles.contains(role))) {
            return;
        }
        deniedAuditClient.recordTenantDenial(BearerTokenContext.get(), user.activeOrganizationId(),
                name(), "Organization role does not grant the required Operations permission");
        throw new Denied();
    }

    static final class Denied extends RuntimeException {
        Denied() {
            super("Operations permission denied");
        }
    }
}
