package com.voltgrid.station.application.host;

import com.voltgrid.station.domain.host.HostFinanceViewMode;
import com.voltgrid.station.domain.host.SiteHostAssignmentStatus;
import com.voltgrid.station.infrastructure.persistence.jpa.JpaSiteHostAssignmentStore;
import com.voltgrid.station.infrastructure.persistence.jpa.SiteEntity;
import com.voltgrid.station.infrastructure.persistence.jpa.SiteHostAssignmentJpaRepository;
import com.voltgrid.station.infrastructure.persistence.jpa.SiteJpaRepository;
import com.voltgrid.station.support.PostgresTestConfiguration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest(
        properties = {
                "spring.kafka.listener.auto-startup=false",
                "voltgrid.security.require-auth=false",
                "voltgrid.ocpp.auth-required=false",
                "voltgrid.ocpp.require-secure-transport=false",
                "management.otlp.metrics.export.enabled=false"
        }
)
@Import(PostgresTestConfiguration.class)
class JpaSiteHostAssignmentStoreIntegrationTests {

    private static final Instant NOW = Instant.parse("2026-12-01T15:15:00Z");
    private static final String ORG = "org_voltgrid_default";
    private static final String SITE = "site_host01_it";

    @Autowired
    private JpaSiteHostAssignmentStore store;

    @Autowired
    private SiteHostAssignmentJpaRepository repository;

    @Autowired
    private SiteJpaRepository siteRepository;

    @BeforeEach
    void clean() {
        repository.deleteAll();
        siteRepository.findById(SITE).ifPresent(siteRepository::delete);
        siteRepository.saveAndFlush(new SiteEntity(SITE, ORG, "HOST-01 IT Site", "ACTIVE"));
    }

    @Test
    void productionBeanIsJpaNotInMemory() {
        assertThat(store).isInstanceOf(JpaSiteHostAssignmentStore.class);
        assertThat(store).isNotInstanceOf(InMemorySiteHostAssignmentStore.class);
    }

    @Test
    void assignRevokeSurviveReloadWithFinanceDisabled() {
        SiteHostAssignmentService service = new SiteHostAssignmentService(
                store,
                Clock.fixed(NOW, ZoneOffset.UTC)
        );
        assertThat(HostPortalQueryService.FINANCE_VIEW_MODE).isEqualTo(HostFinanceViewMode.DISABLED);

        var assigned = service.assign(ORG, SITE, "host-user-1", "admin-1");
        assertThat(assigned.status()).isEqualTo(SiteHostAssignmentStatus.ACTIVE);
        assertThat(service.isAssigned(ORG, SITE, "host-user-1")).isTrue();

        var reloaded = store.findByOrgSiteUser(ORG, SITE, "host-user-1").orElseThrow();
        assertThat(reloaded.id()).isEqualTo(assigned.id());
        assertThat(store.listActiveByOrgUser(ORG, "host-user-1")).hasSize(1);

        var revoked = service.revoke(ORG, SITE, "host-user-1");
        assertThat(revoked.status()).isEqualTo(SiteHostAssignmentStatus.REVOKED);
        assertThat(service.isAssigned(ORG, SITE, "host-user-1")).isFalse();

        var reactivated = service.assign(ORG, SITE, "host-user-1", "admin-2");
        assertThat(reactivated.id()).isEqualTo(assigned.id());
        assertThat(reactivated.status()).isEqualTo(SiteHostAssignmentStatus.ACTIVE);
        assertThat(reactivated.assignedBy()).isEqualTo("admin-2");

        assertThatThrownBy(() -> service.revoke(ORG, SITE, "missing-host"))
                .isInstanceOf(HostSiteAccessDeniedException.class);
    }
}
