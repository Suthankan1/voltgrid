package com.voltgrid.station.api.graphql;

import com.voltgrid.station.api.security.SecurityContext;
import com.voltgrid.station.application.NetworkTransactionQueryService;
import com.voltgrid.station.application.PageBounds;
import com.voltgrid.station.application.StationQueryService;
import com.voltgrid.station.application.StationTransactionQueryService;
import com.voltgrid.station.application.TransactionCompletenessService;
import com.voltgrid.station.application.TransactionPageFilter;
import com.voltgrid.station.application.history.DriverChargingHistoryCatalogService;
import com.voltgrid.station.application.history.DriverChargingHistoryPageFilter;
import com.voltgrid.station.application.history.DriverChargingHistoryQueryService;
import com.voltgrid.station.application.security.TenantAccessDeniedException;
import com.voltgrid.station.application.security.TenantAuthorizationService;
import com.voltgrid.station.application.session.DriverLiveSessionProjectionService;
import com.voltgrid.station.domain.TransactionDataStatus;
import com.voltgrid.station.domain.security.Permission;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.PageRequest;
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.stereotype.Controller;

import java.time.Clock;
import java.util.List;

@Controller
public class StationTransactionGraphQlController {

    private final StationTransactionQueryService queryService;
    private final TransactionCompletenessService completenessService;
    private final NetworkTransactionQueryService networkTransactionQueryService;
    private final StationQueryService stationQueryService;
    private final TenantAuthorizationService tenantAuthorizationService;
    private final DriverLiveSessionProjectionService liveSessionProjectionService;
    private final Clock clock;
    private final DriverChargingHistoryCatalogService historyCatalogService;
    private final DriverChargingHistoryQueryService historyQueryService;

    @Autowired
    public StationTransactionGraphQlController(
            StationTransactionQueryService queryService,
            TransactionCompletenessService completenessService,
            NetworkTransactionQueryService networkTransactionQueryService,
            @org.springframework.lang.Nullable StationQueryService stationQueryService,
            @org.springframework.lang.Nullable TenantAuthorizationService tenantAuthorizationService,
            @org.springframework.lang.Nullable DriverLiveSessionProjectionService liveSessionProjectionService,
            @org.springframework.lang.Nullable Clock clock,
            @org.springframework.lang.Nullable DriverChargingHistoryCatalogService historyCatalogService,
            @org.springframework.lang.Nullable DriverChargingHistoryQueryService historyQueryService
    ) {
        this.queryService = queryService;
        this.completenessService = completenessService;
        this.networkTransactionQueryService = networkTransactionQueryService;
        this.stationQueryService = stationQueryService;
        this.tenantAuthorizationService = tenantAuthorizationService;
        this.liveSessionProjectionService = liveSessionProjectionService;
        this.clock = clock == null ? Clock.systemUTC() : clock;
        this.historyCatalogService = historyCatalogService;
        this.historyQueryService = historyQueryService == null
                ? new DriverChargingHistoryQueryService()
                : historyQueryService;
    }

    public StationTransactionGraphQlController(
            StationTransactionQueryService queryService,
            TransactionCompletenessService completenessService,
            NetworkTransactionQueryService networkTransactionQueryService
    ) {
        this(queryService, completenessService, networkTransactionQueryService, null, null, null, null, null, null);
    }

    public StationTransactionGraphQlController(
            StationTransactionQueryService queryService,
            TransactionCompletenessService completenessService,
            NetworkTransactionQueryService networkTransactionQueryService,
            StationQueryService stationQueryService,
            TenantAuthorizationService tenantAuthorizationService
    ) {
        this(
                queryService,
                completenessService,
                networkTransactionQueryService,
                stationQueryService,
                tenantAuthorizationService,
                null,
                null,
                null,
                null
        );
    }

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

        int boundedPage = PageBounds.resolvePageOrZero(page);
        int boundedSize = PageBounds.resolveSizeOrUnpaginated(size);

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
    public List<NetworkTransactionView> networkTransactions(
            @Argument String organizationId,
            @Argument Integer page,
            @Argument Integer size
    ) {
        String org = organizationId;
        if (tenantAuthorizationService != null) {
            org = tenantAuthorizationService.resolveAuthorizedOrganizationId(organizationId);
            tenantAuthorizationService.assertAuthorized(org, Permission.SESSION_READ);
            tenantAuthorizationService.assertAuthorized(org, Permission.INTEGRITY_READ);
        }

        if (page != null || size != null) {
            int boundedPage = PageBounds.resolvePageOrZero(page);
            int boundedSize = size != null
                    ? PageBounds.requirePageSize(size)
                    : PageBounds.DEFAULT_PAGE_SIZE;
            return networkTransactionQueryService.findPage(
                            boundedPage,
                            boundedSize,
                            new TransactionPageFilter(null, null, null, org)
                    )
                    .content()
                    .stream()
                    .map(NetworkTransactionView::from)
                    .toList();
        }

        // Compatibility path: omitted pagination still caps at MAX_UNPAGINATED_LIMIT via DB pages.
        int remaining = PageBounds.MAX_UNPAGINATED_LIMIT;
        int currentPage = 0;
        var combined = new java.util.ArrayList<NetworkTransactionView>();
        while (remaining > 0) {
            int chunk = Math.min(remaining, PageBounds.MAX_PAGE_SIZE);
            var result = networkTransactionQueryService.findPage(
                    currentPage,
                    chunk,
                    new TransactionPageFilter(null, null, null, org)
            );
            combined.addAll(result.content().stream().map(NetworkTransactionView::from).toList());
            if (!result.hasNext() || result.content().isEmpty()) {
                break;
            }
            remaining -= result.content().size();
            currentPage++;
        }
        return List.copyOf(combined);
    }

    public List<NetworkTransactionView> networkTransactions() {
        return networkTransactions(null, null, null);
    }

    public List<NetworkTransactionView> networkTransactions(String organizationId) {
        return networkTransactions(organizationId, null, null);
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

        int boundedSize = PageBounds.requirePageSize(size);
        int boundedPage = PageBounds.requirePage(page);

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

        int boundedPage = PageBounds.resolvePageOrZero(page);
        int boundedSize = PageBounds.resolveSizeOrUnpaginated(size);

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

        int boundedPage = PageBounds.resolvePageOrZero(page);
        int boundedSize = PageBounds.resolveSizeOrUnpaginated(size);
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


    // --- DRV-05 live session product surface ---

    @QueryMapping
    public LiveSessionView driverLiveSession(
            @Argument String stationId,
            @Argument String transactionId,
            @Argument String organizationId
    ) {
        if (liveSessionProjectionService == null) {
            throw new IllegalStateException("DriverLiveSessionProjectionService unavailable");
        }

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
        if (txOpt.isEmpty()) {
            return null;
        }

        var samples = queryService.findMeterSamples(stationId, transactionId);
        var user = SecurityContext.get();
        String driverSubjectId = user == null ? "" : user.userId();
        // Estimated settlement cost stays unavailable while payment display is DISABLED.
        var snapshot = liveSessionProjectionService.project(
                txOpt.get(),
                samples,
                driverSubjectId,
                clock.instant(),
                null
        );
        return LiveSessionView.from(snapshot);
    }

    // --- DRV-06 charging history product surface ---

    @QueryMapping
    public DriverChargingHistoryPageView driverChargingHistory(
            @Argument String organizationId,
            @Argument String stationId,
            @Argument String transactionId,
            @Argument Integer page,
            @Argument Integer size
    ) {
        if (historyCatalogService == null) {
            throw new IllegalStateException("DriverChargingHistoryCatalogService unavailable");
        }

        String org = organizationId;
        if (tenantAuthorizationService != null && organizationId != null && !organizationId.isBlank()) {
            org = tenantAuthorizationService.resolveAuthorizedOrganizationId(organizationId);
            tenantAuthorizationService.assertAuthorized(org, Permission.SESSION_READ);
        }

        var user = SecurityContext.get();
        String driverSubjectId = user == null ? "" : user.userId();
        int boundedPage = PageBounds.requirePage(page == null ? 0 : page);
        int boundedSize = size == null
                ? PageBounds.DEFAULT_PAGE_SIZE
                : PageBounds.requirePageSize(size);

        var candidates = historyCatalogService.listCandidates(driverSubjectId, org);
        var result = historyQueryService.list(
                candidates,
                new DriverChargingHistoryPageFilter(driverSubjectId, org, stationId, transactionId),
                boundedPage,
                boundedSize
        );
        return new DriverChargingHistoryPageView(
                result.content().stream().map(DriverChargingHistoryItemView::from).toList(),
                result.page(),
                result.size(),
                result.totalElements(),
                result.totalPages(),
                result.hasNext(),
                historyQueryService.exportMode().name()
        );
    }
}
