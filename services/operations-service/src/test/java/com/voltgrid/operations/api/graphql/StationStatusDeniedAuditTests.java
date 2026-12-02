package com.voltgrid.operations.api.graphql;

import com.voltgrid.operations.api.security.BearerTokenContext;
import com.voltgrid.operations.api.security.SecurityContext;
import com.voltgrid.operations.application.StationStatusQueryService;
import com.voltgrid.operations.application.security.DeniedAuditClient;
import com.voltgrid.operations.domain.security.AuthenticatedUser;
import com.voltgrid.operations.domain.security.OrganizationRole;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.server.ResponseStatusException;


import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

@ExtendWith(MockitoExtension.class)
class StationStatusDeniedAuditTests {

    @Mock
    private StationStatusQueryService queryService;

    @Mock
    private DeniedAuditClient deniedAuditClient;

    @AfterEach
    void clearIdentity() {
        SecurityContext.clear();
        BearerTokenContext.clear();
    }

    @Test
    void recordsDeniedAuditWhenRequestedOrganizationDiffersFromActiveTenant() {
        SecurityContext.set(new AuthenticatedUser("ops-user", "ops@example.test", OrganizationRole.ORG_ADMIN, "org-a"));
        BearerTokenContext.set("signed-token");
        var controller = new StationStatusGraphQlController(queryService, deniedAuditClient);

        assertThatThrownBy(() -> controller.stationStatus("station-1", "org-b"))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("403");

        verify(deniedAuditClient).recordTenantDenial(
                "signed-token",
                "org-b",
                "QUERY_STATION_STATUS",
                "Requested organization does not match active tenant context"
        );
        verifyNoInteractions(queryService);
    }
}
