package com.voltgrid.station.api.graphql;

import com.voltgrid.station.application.NetworkTransactionQueryService;
import com.voltgrid.station.application.StationQueryService;
import com.voltgrid.station.application.StationTransactionQueryService;
import com.voltgrid.station.application.TransactionCompletenessService;
import com.voltgrid.station.application.TransactionPageFilter;
import com.voltgrid.station.application.security.TenantAccessDeniedException;
import com.voltgrid.station.application.security.TenantAuthorizationService;
import com.voltgrid.station.domain.TransactionDataStatus;
import com.voltgrid.station.domain.security.Permission;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.PageRequest;
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.stereotype.Controller;

import java.util.List;

@Controller
public class StationTransactionGraphQlController {

    private final StationTransactionQueryService queryService;
    private final TransactionCompletenessService completenessService;
    private final NetworkTransactionQueryService networkTransactionQueryService;
    private final StationQueryService stationQueryService;
    private final TenantAuthorizationService tenantAuthorizationService;

    @Autowired
    public StationTransactionGraphQlController(
            StationTransactionQueryService queryService,
            TransactionCompletenessService completenessService,
            NetworkTransactionQueryService networkTransactionQueryService,
            @org.springframework.lang.Nullable StationQueryService stationQueryService,
            @org.springframework.lang.Nullable TenantAuthorizationService tenantAuthorizationService
    ) {
        this.queryService = queryService;
        this.completenessService = completenessService;
        this.networkTransactionQueryService = networkTransactionQueryService;
        this.stationQueryService = stationQueryService;
        this.tenantAuthorizationService = tenantAuthorizationService;
    }

    public StationTransactionGraphQlController(
            StationTransactionQueryService queryService,
            TransactionCompletenessService completenessService,
            NetworkTransactionQueryService networkTransactionQueryService
    ) {
        this(queryService, completenessService, networkTransactionQueryService, null, null);
    }

    private static final int MAX_UNPAGINATED_LIMIT = 500;
    private static final int MAX_PAGE_SIZE = 100;

    @QueryMapping
    public List<ChargingTransactionView> transactions(
            @Argument String organizationId,
            @Argument Integer page,
            @Argument Integer size
    ) {
        String org = organizationId;
        if (tenantAuthorizationService != null) {
            org = tenantAuthorizationService.resolveAuthorizedOrganizationId(organizationId);
            tenantAuthorizationService.assertAuthorized(org, Permission.SESSION_READ);
        }

        int boundedPage = page != null ? Math.max(0, page) : 0;
        int boundedSize = size != null
                ? Math.min(Math.max(1, size), MAX_PAGE_SIZE)
                : MAX_UNPAGINATED_LIMIT;

        return queryService.findPage(
                        boundedPage,
                        boundedSize,
                        new TransactionPageFilter(null, null, null, org)
                )
                .content()
                .stream()
                .map(ChargingTransactionView::from)
                .toList();
    }

    public List<ChargingTransactionView> transactions() {
        return transactions(null, null, null);
    }

    @QueryMapping
    public List<NetworkTransactionView> networkTransactions(@Argument String organizationId) {
        String org = organizationId;
        if (tenantAuthorizationService != null) {
            org = tenantAuthorizationService.resolveAuthorizedOrganizationId(organizationId);
            tenantAuthorizationService.assertAuthorized(org, Permission.SESSION_READ);
            tenantAuthorizationService.assertAuthorized(org, Permission.INTEGRITY_READ);
        }

        // Cap the non-paged network list with a DB-side page (NetworkTransactionQueryService max size is 100).
        int remaining = MAX_UNPAGINATED_LIMIT;
        int page = 0;
        var combined = new java.util.ArrayList<NetworkTransactionView>();
        while (remaining > 0) {
            int size = Math.min(remaining, MAX_PAGE_SIZE);
            var result = networkTransactionQueryService.findPage(
                    page,
                    size,
                    new TransactionPageFilter(null, null, null, org)
            );
            combined.addAll(result.content().stream().map(NetworkTransactionView::from).toList());
            if (!result.hasNext() || result.content().isEmpty()) {
                break;
            }
            remaining -= result.content().size();
            page++;
        }
        return List.copyOf(combined);
    }

    public List<NetworkTransactionView> networkTransactions() {
        return networkTransactions(null);
    }

    @QueryMapping
    public NetworkTransactionPageView networkTransactionPage(
            @Argument int page,
            @Argument int size,
            @Argument String stationId,
            @Argument String transactionId,
            @Argument TransactionDataStatus integrityStatus,
            @Argument String organizationId
    ) {
        String org = organizationId;
        if (tenantAuthorizationService != null) {
            org = tenantAuthorizationService.resolveAuthorizedOrganizationId(organizationId);
            tenantAuthorizationService.assertAuthorized(org, Permission.SESSION_READ);
            tenantAuthorizationService.assertAuthorized(org, Permission.INTEGRITY_READ);
        }

        int boundedSize = Math.min(Math.max(1, size), MAX_PAGE_SIZE);
        int boundedPage = Math.max(0, page);

        if (stationId != null && !stationId.isBlank() && stationQueryService != null && org != null && !org.isBlank()) {
            var stationOpt = stationQueryService.findByIdAndOrganizationId(stationId, org);
            if (stationOpt.isEmpty()) {
                throw new TenantAccessDeniedException("Station not found or access denied: " + stationId);
            }
        }

        return NetworkTransactionPageView.from(
                networkTransactionQueryService.findPage(
                        boundedPage,
                        boundedSize,
                        new TransactionPageFilter(
                                stationId,
                                transactionId,
                                integrityStatus,
                                org
                        )
                )
        );
    }

    @QueryMapping
    public List<ChargingTransactionView> stationTransactions(
            @Argument String stationId,
            @Argument String organizationId,
            @Argument Integer page,
            @Argument Integer size
    ) {
        String org = organizationId;
        if (tenantAuthorizationService != null) {
            org = tenantAuthorizationService.resolveAuthorizedOrganizationId(organizationId);
            tenantAuthorizationService.assertAuthorized(org, Permission.SESSION_READ);
        }

        int boundedPage = page != null ? Math.max(0, page) : 0;
        int boundedSize = size != null
                ? Math.min(Math.max(1, size), MAX_PAGE_SIZE)
                : MAX_UNPAGINATED_LIMIT;

        return queryService.findPage(
                        boundedPage,
                        boundedSize,
                        new TransactionPageFilter(stationId, null, null, org)
                )
                .content()
                .stream()
                .map(ChargingTransactionView::from)
                .toList();
    }

    public List<ChargingTransactionView> stationTransactions(
            String stationId,
            String organizationId
    ) {
        return stationTransactions(stationId, organizationId, null, null);
    }

    @QueryMapping
    public ChargingTransactionView transaction(
            @Argument String stationId,
            @Argument String transactionId,
            @Argument String organizationId
    ) {
        String org = organizationId;
        if (tenantAuthorizationService != null) {
            org = tenantAuthorizationService.resolveAuthorizedOrganizationId(organizationId);
            tenantAuthorizationService.assertAuthorized(org, Permission.SESSION_READ);
        }

        if (stationQueryService != null && org != null && !org.isBlank()) {
            var stationOpt = stationQueryService.findByIdAndOrganizationId(stationId, org);
            if (stationOpt.isEmpty()) {
                throw new TenantAccessDeniedException("Station not found or access denied: " + stationId);
            }
        }

        var txOpt = (org != null && !org.isBlank())
                ? queryService.findByIdAndOrganizationId(stationId, transactionId, org)
                : queryService.findById(stationId, transactionId);

        return txOpt.map(ChargingTransactionView::from).orElse(null);
    }

    @QueryMapping
    public List<TransactionMeterSampleView> transactionMeterSamples(
            @Argument String stationId,
            @Argument String transactionId,
            @Argument String organizationId,
            @Argument Integer page,
            @Argument Integer size
    ) {
        String org = organizationId;
        if (tenantAuthorizationService != null) {
            org = tenantAuthorizationService.resolveAuthorizedOrganizationId(organizationId);
            tenantAuthorizationService.assertAuthorized(org, Permission.METER_READ);
        }

        if (stationQueryService != null && org != null && !org.isBlank()) {
            var stationOpt = stationQueryService.findByIdAndOrganizationId(stationId, org);
            if (stationOpt.isEmpty()) {
                throw new TenantAccessDeniedException("Station not found or access denied: " + stationId);
            }
        }

        int boundedPage = page != null ? Math.max(0, page) : 0;
        int boundedSize = size != null
                ? Math.min(Math.max(1, size), MAX_PAGE_SIZE)
                : MAX_UNPAGINATED_LIMIT;
        var pageable = PageRequest.of(boundedPage, boundedSize);

        var list = (org != null && !org.isBlank())
                ? queryService.findMeterSamplesAndOrganizationId(stationId, transactionId, org, pageable)
                : queryService.findMeterSamples(stationId, transactionId, pageable);

        return list.stream()
                .map(TransactionMeterSampleView::from)
                .toList();
    }

    public List<TransactionMeterSampleView> transactionMeterSamples(
            String stationId,
            String transactionId,
            String organizationId
    ) {
        return transactionMeterSamples(stationId, transactionId, organizationId, null, null);
    }

    @QueryMapping
    public TransactionCompletenessView transactionCompleteness(
            @Argument String stationId,
            @Argument String transactionId,
            @Argument String organizationId
    ) {
        String org = organizationId;
        if (tenantAuthorizationService != null) {
            org = tenantAuthorizationService.resolveAuthorizedOrganizationId(organizationId);
            tenantAuthorizationService.assertAuthorized(org, Permission.INTEGRITY_READ);
        }

        if (stationQueryService != null && org != null && !org.isBlank()) {
            var stationOpt = stationQueryService.findByIdAndOrganizationId(stationId, org);
            if (stationOpt.isEmpty()) {
                throw new TenantAccessDeniedException("Station not found or access denied: " + stationId);
            }
        }

        return TransactionCompletenessView.from(
                completenessService.calculate(
                        stationId,
                        transactionId
                )
        );
    }
}
