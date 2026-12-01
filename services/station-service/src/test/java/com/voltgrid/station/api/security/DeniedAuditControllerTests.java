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
}
