package com.voltgrid.station.api.security;

import com.voltgrid.station.application.security.AdministrativeAuditService;
import com.voltgrid.station.domain.security.AuthenticatedUser;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

@ExtendWith(MockitoExtension.class)
class DeniedAuditControllerTests {

    @Mock
    private AdministrativeAuditService audit;

    @AfterEach
    void clearIdentity() {
        SecurityContext.clear();
    }

    @Test
    void recordsDeniedAuditForAuthenticatedPeerService() {
        SecurityContext.set(new AuthenticatedUser("ops-user", "ops@example.test", Set.of(), "org-a"));
        var controller = new DeniedAuditController(audit);

        var response = controller.record(new DeniedAuditController.DeniedAuditRequest(
                "OPERATIONS_TENANT_ACCESS_DENIED",
                "org-b",
                "ORGANIZATION",
                "org-b",
                "QUERY_STATION_STATUS",
                "Requested organization does not match active tenant context",
                null
        ));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.ACCEPTED);
        verify(audit).recordDeniedEvent(
                eq("OPERATIONS_TENANT_ACCESS_DENIED"),
                eq("ops-user"),
                eq("USER"),
                eq("org-b"),
                eq("ORGANIZATION"),
                eq("org-b"),
                eq("QUERY_STATION_STATUS"),
                eq("Requested organization does not match active tenant context"),
                isNull()
        );
    }

    @Test
    void rejectsUnauthenticatedDeniedAuditIngest() {
        var controller = new DeniedAuditController(audit);
        var response = controller.record(new DeniedAuditController.DeniedAuditRequest(
                "OPERATIONS_TENANT_ACCESS_DENIED",
                "org-b",
                "ORGANIZATION",
                null,
                "QUERY_STATION_STATUS",
                "denied",
                null
        ));
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        verifyNoInteractions(audit);
    }

    @Test
    void recordsServerDerivedActorWithCorrelationAndDoesNotAcceptClientActor() {
        SecurityContext.set(new AuthenticatedUser("server-actor", "server@example.test", Set.of(), "org-a"));
        var controller = new DeniedAuditController(audit);

        var response = controller.record(new DeniedAuditController.DeniedAuditRequest(
                "OPERATIONS_PERMISSION_DENIED",
                "org-a",
                "FRAUD_RULE",
                "rule-9",
                "UPSERT_FRAUD_RULE",
                "Organization role does not grant the required Operations permission",
                "corr-eng-202-12"
        ));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.ACCEPTED);
        // Actor comes from SecurityContext only; request body has no actor field.
        verify(audit).recordDeniedEvent(
                eq("OPERATIONS_PERMISSION_DENIED"),
                eq("server-actor"),
                eq("USER"),
                eq("org-a"),
                eq("FRAUD_RULE"),
                eq("rule-9"),
                eq("UPSERT_FRAUD_RULE"),
                eq("Organization role does not grant the required Operations permission"),
                eq("corr-eng-202-12")
        );
    }
}
