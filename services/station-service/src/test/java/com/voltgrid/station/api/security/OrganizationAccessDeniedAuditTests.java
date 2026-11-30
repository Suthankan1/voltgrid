package com.voltgrid.station.api.security;

import com.voltgrid.station.application.security.AdministrativeAuditService;
import com.voltgrid.station.application.security.TenantAccessDeniedException;
import com.voltgrid.station.application.security.TenantAuthorizationService;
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
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OrganizationAccessDeniedAuditTests {

    @Mock
    private TenantAuthorizationService authorization;

    @Mock
    private AdministrativeAuditService audit;

    @AfterEach
    void clearIdentity() {
        SecurityContext.clear();
    }

    @Test
    void recordsDeniedAuditWhenOrganizationAccessIsRejected() {
        SecurityContext.set(new AuthenticatedUser("intruder", "intruder@example.test", Set.of(), "org-a"));
        when(authorization.authorizedRole("org-b")).thenThrow(TenantAccessDeniedException.of(
                "Active organization membership required",
                "ACCESS_DENIED",
                "org-b",
                "ORGANIZATION",
                "org-b",
                "AUTHORIZE"
        ));

        var controller = new OrganizationAccessController(authorization, audit);
        var response = controller.switchOrganization("org-b");

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        verify(audit).recordDeniedEvent(
                eq("ORGANIZATION_ACCESS_DENIED"),
                eq("intruder"),
                eq("USER"),
                eq("org-b"),
                eq("ORGANIZATION"),
                eq("org-b"),
                eq("SELECT_CONTEXT"),
                eq("Active organization membership required"),
                isNull()
        );
    }
}
