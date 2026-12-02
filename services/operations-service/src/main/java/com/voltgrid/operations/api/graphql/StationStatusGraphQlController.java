package com.voltgrid.operations.api.graphql;

import com.voltgrid.operations.api.security.BearerTokenContext;
import com.voltgrid.operations.api.security.SecurityContext;
import com.voltgrid.operations.application.StationStatusQueryService;
import com.voltgrid.operations.application.security.DeniedAuditClient;
import org.springframework.data.domain.ScrollPosition;
import org.springframework.data.domain.Window;
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.graphql.data.query.ScrollSubrange;
import org.springframework.stereotype.Controller;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

@Controller
public class StationStatusGraphQlController {

    private final StationStatusQueryService queryService;
    private final DeniedAuditClient deniedAuditClient;

    @Value("${voltgrid.security.require-auth:true}")
    private boolean requireAuth = true;

    public StationStatusGraphQlController(
            StationStatusQueryService queryService,
            DeniedAuditClient deniedAuditClient
    ) {
        this.queryService = queryService;
        this.deniedAuditClient = deniedAuditClient;
    }

    @QueryMapping
    public StationStatusView stationStatus(
            @Argument String stationId,
            @Argument String organizationId
    ) {
        String targetOrg = authorizedOrganization(organizationId, OperationsPermission.STATION_STATUS_READ);

        return queryService.findByStationIdAndOrganizationId(
                stationId,
                targetOrg
        );
    }

    @QueryMapping
    public Window<StationStatusView> stationStatuses(
            @Argument("status")
            StationOperationalStatus status,
            @Argument
            String organizationId,
            ScrollSubrange subrange
    ) {
        String targetOrg = authorizedOrganization(organizationId, OperationsPermission.STATION_STATUS_READ);

        var position =
                subrange
                        .position()
                        .orElse(
                                ScrollPosition.keyset()
                        );

        var count =
                subrange
                        .count()
                        .orElse(
                                StationStatusQueryService.DEFAULT_PAGE_SIZE
                        );

        return queryService.findAllByOrganizationId(
                position,
                count,
                status,
                targetOrg
        );
    }
    private String authorizedOrganization(String requestedOrganizationId, OperationsPermission permission) {
        var user = SecurityContext.get();
        if (user == null) {
            if (requireAuth) throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Organization access denied");
            return requestedOrganizationId;
        }
        if (requestedOrganizationId != null && !requestedOrganizationId.equals(user.activeOrganizationId())) {
            deniedAuditClient.recordTenantDenial(
                    BearerTokenContext.get(),
                    requestedOrganizationId,
                    "QUERY_STATION_STATUS",
                    "Requested organization does not match active tenant context"
            );
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN, "Organization access denied");
        }
        permission.require(user, deniedAuditClient);
        return user.activeOrganizationId();
    }
}
