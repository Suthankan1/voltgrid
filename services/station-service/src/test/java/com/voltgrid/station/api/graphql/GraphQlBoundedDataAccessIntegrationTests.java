package com.voltgrid.station.api.graphql;

import com.voltgrid.station.api.security.SecurityContext;
import com.voltgrid.station.application.StationRegistrationService;
import com.voltgrid.station.domain.StationStatus;
import com.voltgrid.station.domain.TransactionStatus;
import com.voltgrid.station.domain.security.AuthenticatedUser;
import com.voltgrid.station.infrastructure.persistence.jpa.ChargingTransactionEntity;
import com.voltgrid.station.infrastructure.persistence.jpa.ChargingTransactionId;
import com.voltgrid.station.infrastructure.persistence.jpa.ChargingTransactionJpaRepository;
import com.voltgrid.station.infrastructure.persistence.jpa.OrganizationEntity;
import com.voltgrid.station.infrastructure.persistence.jpa.OrganizationJpaRepository;
import com.voltgrid.station.infrastructure.persistence.jpa.OrganizationMembershipEntity;
import com.voltgrid.station.infrastructure.persistence.jpa.OrganizationMembershipJpaRepository;
import com.voltgrid.station.infrastructure.persistence.jpa.SiteEntity;
import com.voltgrid.station.infrastructure.persistence.jpa.SiteJpaRepository;
import com.voltgrid.station.infrastructure.persistence.jpa.TransactionMeterSampleEntity;
import com.voltgrid.station.infrastructure.persistence.jpa.TransactionMeterSampleJpaRepository;
import com.voltgrid.station.support.PostgresTestConfiguration;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

import com.voltgrid.station.application.InvalidPageSizeException;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest(
        properties = {
                "voltgrid.kafka.outbox.relay-enabled=false",
                "voltgrid.security.require-auth=false"
        }
)
@Import(PostgresTestConfiguration.class)
class GraphQlBoundedDataAccessIntegrationTests {

    @Autowired
    private StationGraphQlController stationController;

    @Autowired
    private StationTransactionGraphQlController transactionController;

    @Autowired
    private StationRegistrationService registrationService;

    @Autowired
    private com.voltgrid.station.application.StationWriter stationWriter;

    @Autowired
    private com.voltgrid.station.application.StationReader stationReader;

    @Autowired
    private ChargingTransactionJpaRepository transactionRepository;

    @Autowired
    private TransactionMeterSampleJpaRepository meterSampleRepository;

    @Autowired
    private OrganizationJpaRepository organizationRepository;

    @Autowired
    private OrganizationMembershipJpaRepository membershipRepository;

    @Autowired
    private SiteJpaRepository siteRepository;

    @BeforeEach
    void setupStations() {
        SecurityContext.clear();
        for (int i = 1; i <= 25; i++) {
            String stationId = String.format("STATION-PAGE-%03d", i);
            if (stationReader.findById(stationId).isEmpty()) {
                stationWriter.save(new com.voltgrid.station.domain.ChargingStation(
                        stationId,
                        "Paged Station " + i,
                        StationStatus.ONLINE,
                        null,
                        "org_voltgrid_default",
                        null,
                        0L,
                        0L
                ));
            }
        }
    }

    @Test
    void shouldReturnBoundedPaginatedStations() {
        // Page 0, Size 10
        var page0 = stationController.stations("org_voltgrid_default", 0, 10);
        assertThat(page0).hasSize(10);
        assertThat(page0.get(0).id()).isEqualTo("STATION-PAGE-001");

        // Page 1, Size 10
        var page1 = stationController.stations("org_voltgrid_default", 1, 10);
        assertThat(page1).hasSize(10);
        assertThat(page1.get(0).id()).isEqualTo("STATION-PAGE-011");

        // Page 2, Size 10 (remaining 5)
        var page2 = stationController.stations("org_voltgrid_default", 2, 10);
        assertThat(page2).hasSize(5);

        // Page 3, Size 10 (out of bounds)
        var page3 = stationController.stations("org_voltgrid_default", 3, 10);
        assertThat(page3).isEmpty();
    }

    @Test
    void shouldEnforceMaxUnpaginatedLimitWhenPaginationOmitted() {
        var stations = stationController.stations("org_voltgrid_default", null, null);
        assertThat(stations.size()).isLessThanOrEqualTo(500);
        assertThat(stations.size()).isGreaterThanOrEqualTo(25);
    }

    @Test
    void shouldRejectExplicitPageSizeAboveMaximum() {
        assertThatThrownBy(() -> stationController.stations("org_voltgrid_default", 0, 101))
                .isInstanceOf(InvalidPageSizeException.class)
                .hasMessageContaining("between 1 and 100");

        assertThatThrownBy(() -> transactionController.transactions("org_voltgrid_default", 0, 0))
                .isInstanceOf(InvalidPageSizeException.class);

        assertThatThrownBy(() -> transactionController.networkTransactionPage(
                0, 101, null, null, null, "org_voltgrid_default"
        )).isInstanceOf(InvalidPageSizeException.class);
    }

    @Test
    void pagesStationsWithStableOrganizationScopedOrderingFromTheDatabase() {
        var page0 = stationController.stations("org_voltgrid_default", 0, 5);
        var page1 = stationController.stations("org_voltgrid_default", 1, 5);

        assertThat(page0).extracting(com.voltgrid.station.domain.ChargingStation::id)
                .containsExactly(
                        "STATION-PAGE-001",
                        "STATION-PAGE-002",
                        "STATION-PAGE-003",
                        "STATION-PAGE-004",
                        "STATION-PAGE-005");
        assertThat(page1).extracting(com.voltgrid.station.domain.ChargingStation::id)
                .containsExactly(
                        "STATION-PAGE-006",
                        "STATION-PAGE-007",
                        "STATION-PAGE-008",
                        "STATION-PAGE-009",
                        "STATION-PAGE-010");
        assertThat(page0).doesNotContainAnyElementsOf(page1);
    }

    @Test
    void pagesOrganizationTransactionsAndStationTransactionsFromTheDatabase() {
        String stationId = "STATION-PAGE-001";
        Instant base = Instant.parse("2026-02-01T10:00:00Z");
        for (int i = 1; i <= 12; i++) {
            String txId = String.format("TX-PAGE-%03d", i);
            if (transactionRepository.findById(new ChargingTransactionId(stationId, txId)).isEmpty()) {
                transactionRepository.save(new ChargingTransactionEntity(
                        new ChargingTransactionId(stationId, txId),
                        1,
                        1,
                        TransactionStatus.ENDED,
                        base.plusSeconds(i),
                        base.plusSeconds(i + 30),
                        1
                ));
            }
        }

        var page0 = transactionController.transactions("org_voltgrid_default", 0, 5);
        var page1 = transactionController.transactions("org_voltgrid_default", 1, 5);
        assertThat(page0).hasSize(5);
        assertThat(page1).hasSize(5);
        assertThat(page0).extracting(ChargingTransactionView::transactionId)
                .doesNotContainAnyElementsOf(page1.stream().map(ChargingTransactionView::transactionId).toList());

        var stationPage0 = transactionController.stationTransactions(stationId, "org_voltgrid_default", 0, 4);
        var stationPage2 = transactionController.stationTransactions(stationId, "org_voltgrid_default", 2, 4);
        assertThat(stationPage0).hasSize(4);
        assertThat(stationPage2).hasSize(4);
        assertThat(stationPage0).extracting(ChargingTransactionView::transactionId)
                .doesNotContainAnyElementsOf(
                        stationPage2.stream().map(ChargingTransactionView::transactionId).toList());
    }

    @Test
    void pagesMeterSamplesFromTheDatabase() {
        String stationId = "STATION-PAGE-002";
        String txId = "TX-METER-PAGE";
        Instant base = Instant.parse("2026-02-01T12:00:00Z");
        if (transactionRepository.findById(new ChargingTransactionId(stationId, txId)).isEmpty()) {
            transactionRepository.save(new ChargingTransactionEntity(
                    new ChargingTransactionId(stationId, txId),
                    1,
                    1,
                    TransactionStatus.ENDED,
                    base,
                    base.plusSeconds(60),
                    20
            ));
        }
        for (int i = 1; i <= 15; i++) {
            int sequence = i;
            boolean exists = meterSampleRepository
                    .findByStationIdAndTransactionIdOrderBySampledAtAscIdAsc(stationId, txId)
                    .stream()
                    .anyMatch(sample -> sample.getSequenceNumber() == sequence);
            if (!exists) {
                meterSampleRepository.save(new TransactionMeterSampleEntity(
                        stationId,
                        txId,
                        sequence,
                        base.plusSeconds(sequence),
                        BigDecimal.valueOf(sequence),
                        "Energy.Active.Import.Register",
                        null,
                        null,
                        null,
                        "kWh",
                        0
                ));
            }
        }

        var page0 = transactionController.transactionMeterSamples(
                stationId, txId, "org_voltgrid_default", 0, 5);
        var page1 = transactionController.transactionMeterSamples(
                stationId, txId, "org_voltgrid_default", 1, 5);
        assertThat(page0).extracting(TransactionMeterSampleView::sequenceNumber)
                .containsExactly(1, 2, 3, 4, 5);
        assertThat(page1).extracting(TransactionMeterSampleView::sequenceNumber)
                .containsExactly(6, 7, 8, 9, 10);
    }

    @Test
    void pagesOrganizationMembersAndSitesFromTheDatabase() {
        String orgId = "org_voltgrid_default";
        if (organizationRepository.findById(orgId).isEmpty()) {
            organizationRepository.save(new OrganizationEntity(orgId, "Default Org", "ACTIVE"));
        }
        for (int i = 1; i <= 12; i++) {
            String memberId = String.format("member-page-%03d", i);
            String userId = String.format("user-page-%03d", i);
            if (membershipRepository.findById(memberId).isEmpty()) {
                membershipRepository.save(new OrganizationMembershipEntity(
                        memberId, orgId, userId, userId + "@example.test", "SUPPORT", "ACTIVE"));
            }
            String siteId = String.format("site-page-%03d", i);
            if (siteRepository.findById(siteId).isEmpty()) {
                siteRepository.save(new SiteEntity(siteId, orgId, "Site " + i, "ACTIVE"));
            }
        }

        var memberPage0 = stationController.organizationMembers(orgId, 0, 5);
        var memberPage1 = stationController.organizationMembers(orgId, 1, 5);
        assertThat(memberPage0).extracting(OrganizationMembershipEntity::getId)
                .containsExactly("member-page-001", "member-page-002", "member-page-003",
                        "member-page-004", "member-page-005");
        assertThat(memberPage1).extracting(OrganizationMembershipEntity::getId)
                .containsExactly("member-page-006", "member-page-007", "member-page-008",
                        "member-page-009", "member-page-010");

        var sitePage0 = stationController.sites(orgId, 0, 4);
        var sitePage1 = stationController.sites(orgId, 1, 4);
        assertThat(sitePage0).extracting(SiteEntity::getId)
                .containsExactly("site-page-001", "site-page-002", "site-page-003", "site-page-004");
        assertThat(sitePage1).extracting(SiteEntity::getId)
                .containsExactly("site-page-005", "site-page-006", "site-page-007", "site-page-008");

        var unpagedMembers = stationController.organizationMembers(orgId, null, null);
        assertThat(unpagedMembers.size()).isLessThanOrEqualTo(500);
        assertThat(unpagedMembers.size()).isGreaterThanOrEqualTo(12);
    }

    @Test
    void pagesOrganizationsForPlatformAdminFromTheDatabase() {
        for (int i = 1; i <= 8; i++) {
            String orgId = String.format("org-bound-%03d", i);
            if (organizationRepository.findById(orgId).isEmpty()) {
                organizationRepository.save(new OrganizationEntity(orgId, "Bound Org " + i, "ACTIVE"));
            }
        }
        SecurityContext.set(new AuthenticatedUser(
                "platform-admin", "admin@example.test", Set.of("PLATFORM_ADMIN"), null));

        var page0 = stationController.organizations(0, 3);
        var page1 = stationController.organizations(1, 3);
        assertThat(page0).hasSize(3);
        assertThat(page1).hasSize(3);
        assertThat(page0).extracting(OrganizationEntity::getId)
                .doesNotContainAnyElementsOf(page1.stream().map(OrganizationEntity::getId).toList());
        assertThat(stationController.organizations(null, null).size()).isLessThanOrEqualTo(500);
    }

    @AfterEach
    void clearSecurityContext() {
        SecurityContext.clear();
    }
}
