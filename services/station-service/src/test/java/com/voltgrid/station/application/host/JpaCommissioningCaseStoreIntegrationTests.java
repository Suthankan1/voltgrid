package com.voltgrid.station.application.host;

import com.voltgrid.station.domain.host.CommissioningActivationDecision;
import com.voltgrid.station.domain.host.CommissioningCaseStatus;
import com.voltgrid.station.domain.host.CommissioningEvidenceType;
import com.voltgrid.station.infrastructure.persistence.jpa.CommissioningCaseJpaRepository;
import com.voltgrid.station.infrastructure.persistence.jpa.CommissioningEvidenceJpaRepository;
import com.voltgrid.station.infrastructure.persistence.jpa.JpaCommissioningCaseStore;
import com.voltgrid.station.infrastructure.persistence.jpa.SiteEntity;
import com.voltgrid.station.infrastructure.persistence.jpa.SiteJpaRepository;
import com.voltgrid.station.support.PostgresTestConfiguration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;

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
class JpaCommissioningCaseStoreIntegrationTests {

    private static final Instant NOW = Instant.parse("2026-12-01T15:30:00Z");
    private static final String ORG = "org_voltgrid_default";
    private static final String SITE = "site_host02_it";
    private static final String TECH = "tech-1";
    private static final String REVIEWER = "reviewer-1";

    @Autowired
    private JpaCommissioningCaseStore store;

    @Autowired
    private CommissioningCaseJpaRepository caseRepository;

    @Autowired
    private CommissioningEvidenceJpaRepository evidenceRepository;

    @Autowired
    private SiteJpaRepository siteRepository;

    @BeforeEach
    void clean() {
        evidenceRepository.deleteAll();
        caseRepository.deleteAll();
        siteRepository.findById(SITE).ifPresent(siteRepository::delete);
        siteRepository.saveAndFlush(new SiteEntity(SITE, ORG, "HOST-02 IT Site", "ACTIVE"));
    }

    @Test
    void productionBeanIsJpaNotInMemory() {
        assertThat(store).isInstanceOf(JpaCommissioningCaseStore.class);
        assertThat(store).isNotInstanceOf(InMemoryCommissioningCaseStore.class);
    }

    @Test
    void draftSubmitApproveSurviveReloadAndGateAllows() {
        Clock clock = Clock.fixed(NOW, ZoneOffset.UTC);
        CommissioningCaseService service = new CommissioningCaseService(store, clock);
        CommissioningActivationGate gate = new CommissioningActivationGate(store, clock);

        assertThat(gate.evaluate(ORG, SITE).allowed()).isFalse();

        var draft = service.openDraft(ORG, SITE, CommissioningActivationGate.DEFAULT_CASE_KEY, new BigDecimal("22.000"), TECH);
        assertThat(draft.status()).isEqualTo(CommissioningCaseStatus.DRAFT);
        assertThat(draft.version()).isOne();

        for (CommissioningEvidenceType type : CommissioningCaseService.REQUIRED_EVIDENCE) {
            service.attachEvidence(draft.id(), type, "s3://evidence/" + type.name().toLowerCase(), "sha-" + type.name(), TECH);
        }

        var submitted = service.submit(draft.id(), TECH);
        assertThat(submitted.status()).isEqualTo(CommissioningCaseStatus.SUBMITTED);
        assertThat(store.findById(draft.id()).orElseThrow().evidence()).hasSize(CommissioningCaseService.REQUIRED_EVIDENCE.size());

        var approved = service.approve(draft.id(), REVIEWER, NOW.plusSeconds(86_400));
        assertThat(approved.status()).isEqualTo(CommissioningCaseStatus.APPROVED);

        var reloaded = store.findLatest(ORG, SITE, CommissioningActivationGate.DEFAULT_CASE_KEY).orElseThrow();
        assertThat(reloaded.id()).isEqualTo(draft.id());
        assertThat(reloaded.status()).isEqualTo(CommissioningCaseStatus.APPROVED);

        CommissioningActivationDecision decision = gate.evaluate(ORG, SITE);
        assertThat(decision.allowed()).isTrue();
    }
}
