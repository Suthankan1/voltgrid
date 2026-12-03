package com.voltgrid.station.api.graphql;

import com.voltgrid.station.api.security.SecurityContext;
import com.voltgrid.station.application.security.TenantAuthorizationService;
import com.voltgrid.station.application.waitlist.WaitlistService;
import com.voltgrid.station.application.waitlist.WaitlistStore;
import com.voltgrid.station.domain.security.AuthenticatedUser;
import com.voltgrid.station.domain.security.Permission;
import com.voltgrid.station.domain.waitlist.WaitlistEntry;
import com.voltgrid.station.domain.waitlist.WaitlistStatus;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.graphql.test.autoconfigure.GraphQlTest;
import org.springframework.context.annotation.Import;
import org.springframework.graphql.test.tester.GraphQlTester;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.time.Instant;
import java.util.Optional;
import java.util.Set;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@GraphQlTest(WaitlistGraphQlController.class)
@Import(StationGraphQlExceptionHandler.class)
class WaitlistGraphQlControllerTests {

    @Autowired
    private GraphQlTester graphQlTester;

    @MockitoBean
    private WaitlistService waitlistService;

    @MockitoBean
    private WaitlistStore waitlistStore;

    @MockitoBean
    private TenantAuthorizationService tenantAuthorizationService;

    @BeforeEach
    void setUp() {
        when(tenantAuthorizationService.resolveAuthorizedOrganizationId(any())).thenReturn("org-a");
        SecurityContext.set(new AuthenticatedUser("drv-1", "drv@voltgrid.lk", Set.of("DRIVER"), "org-a"));
    }

    @AfterEach
    void tearDown() {
        SecurityContext.clear();
    }

    @Test
    void shouldReportGuaranteedStartDisabled() {
        graphQlTester.document("""
                query {
                  waitlistStatus(organizationId: "org-a") {
                    guaranteedStartTimeMode
                    guaranteedStartEnabled
                    etaAlwaysUncertain
                    minEtaSamples
                  }
                }
                """)
                .execute()
                .path("waitlistStatus.guaranteedStartTimeMode").entity(String.class).isEqualTo("DISABLED")
                .path("waitlistStatus.guaranteedStartEnabled").entity(Boolean.class).isEqualTo(false)
                .path("waitlistStatus.etaAlwaysUncertain").entity(Boolean.class).isEqualTo(true)
                .path("waitlistStatus.minEtaSamples").entity(Integer.class).isEqualTo(5);

        verify(tenantAuthorizationService).assertAuthorized("org-a", Permission.SESSION_READ);
    }

    @Test
    void shouldJoinAndCancelWithoutGuaranteedStart() {
        WaitlistEntry waiting = sample(WaitlistStatus.WAITING);
        WaitlistEntry canceled = sample(WaitlistStatus.CANCELED);
        when(waitlistService.join(eq("org-a"), eq("drv-1"), eq("st-1"), eq(1), eq(2), eq(600)))
                .thenReturn(waiting);
        when(waitlistService.mayClaimGuaranteedStartTime(any())).thenReturn(false);
        when(waitlistStore.findById("wl_1")).thenReturn(Optional.of(waiting));
        when(waitlistService.cancel("wl_1", "drv-1")).thenReturn(canceled);

        graphQlTester.document("""
                mutation {
                  joinWaitlist(input: {
                    organizationId: "org-a"
                    stationId: "st-1"
                    evseId: 1
                    historicalSessionSamples: 2
                    medianSessionSeconds: 600
                  }) {
                    id
                    position
                    etaUncertain
                    guaranteedStartClaimed
                    status
                  }
                }
                """)
                .execute()
                .path("joinWaitlist.id").entity(String.class).isEqualTo("wl_1")
                .path("joinWaitlist.etaUncertain").entity(Boolean.class).isEqualTo(true)
                .path("joinWaitlist.guaranteedStartClaimed").entity(Boolean.class).isEqualTo(false);

        graphQlTester.document("""
                mutation {
                  cancelWaitlistEntry(input: {
                    organizationId: "org-a"
                    entryId: "wl_1"
                  }) {
                    status
                    guaranteedStartClaimed
                  }
                }
                """)
                .execute()
                .path("cancelWaitlistEntry.status").entity(String.class).isEqualTo("CANCELED")
                .path("cancelWaitlistEntry.guaranteedStartClaimed").entity(Boolean.class).isEqualTo(false);

        verify(tenantAuthorizationService, atLeastOnce()).assertAuthorized("org-a", Permission.DRIVER_COMMAND);
    }

    private static final String STATION_WAITLIST = """
            query {
              stationWaitlist(organizationId: "org-a", stationId: "st-1", evseId: 1) {
                id
                position
                driverSubjectId
                etaUncertain
              }
            }
            """;

    @Test
    void shouldReturnOnlyTheCallersEntryWithItsActualQueuePosition() {
        when(waitlistStore.findActive("org-a", "st-1", 1, "drv-1"))
                .thenReturn(Optional.of(sample("org-a", "drv-1", 3, WaitlistStatus.WAITING)));
        when(waitlistService.mayClaimGuaranteedStartTime(any())).thenReturn(false);

        graphQlTester.document(STATION_WAITLIST).execute()
                .path("stationWaitlist").entityList(Object.class).hasSize(1)
                .path("stationWaitlist[0].id").entity(String.class).isEqualTo("wl_1")
                .path("stationWaitlist[0].position").entity(Integer.class).isEqualTo(3)
                .path("stationWaitlist[0].driverSubjectId").entity(String.class).isEqualTo("drv-1")
                .path("stationWaitlist[0].etaUncertain").entity(Boolean.class).isEqualTo(true);
    }

    @Test
    void shouldSuppressForeignDriversAndTenantsEvenWhenTheStoreReturnsThem() {
        when(waitlistStore.findActive("org-a", "st-1", 1, "drv-1"))
                .thenReturn(
                        Optional.of(sample("org-a", "drv-2", 2, WaitlistStatus.WAITING)),
                        Optional.of(sample("org-b", "drv-1", 1, WaitlistStatus.NOTIFIED))
                );

        graphQlTester.document(STATION_WAITLIST).execute()
                .path("stationWaitlist").entityList(Object.class).hasSize(0);
        graphQlTester.document(STATION_WAITLIST).execute()
                .path("stationWaitlist").entityList(Object.class).hasSize(0);
    }

    private static WaitlistEntry sample(WaitlistStatus status) {
        return sample("org-a", "drv-1", 1, status);
    }

    private static WaitlistEntry sample(String org, String driverId, int position, WaitlistStatus status) {
        return new WaitlistEntry(
                "wl_1", org, driverId, "st-1", 1, position, status,
                Instant.parse("2026-12-01T11:00:00Z"),
                600, 2, true,
                Instant.parse("2026-12-01T10:00:00Z"),
                Instant.parse("2026-12-01T10:05:00Z")
        );
    }
}
