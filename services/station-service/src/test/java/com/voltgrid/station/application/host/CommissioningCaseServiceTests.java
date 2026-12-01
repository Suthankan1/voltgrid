package com.voltgrid.station.application.host;

import com.voltgrid.station.domain.host.CommissioningCaseStatus;
import com.voltgrid.station.domain.host.CommissioningEvidenceType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CommissioningCaseServiceTests {

    private static final Instant NOW = Instant.parse("2026-12-01T06:30:00Z");
    private static final Clock CLOCK = Clock.fixed(NOW, ZoneOffset.UTC);

    private CommissioningCaseService cases;
    private CommissioningActivationGate gate;

    @BeforeEach
    void setUp() {
        InMemoryCommissioningCaseStore store = new InMemoryCommissioningCaseStore();
        cases = new CommissioningCaseService(store, CLOCK);
        gate = new CommissioningActivationGate(store, CLOCK);
    }

    @Test
    void missingEvidenceAndUnauthorizedActorsAreDenied() {
        var draft = cases.openDraft("org-a", "site-1", CommissioningActivationGate.DEFAULT_CASE_KEY,
                new BigDecimal("22.000"), "tech-1");

        assertThat(gate.evaluate("org-a", "site-1").allowed()).isFalse();
        assertThat(gate.evaluate("org-a", "site-1").reasonCode()).isEqualTo("COMMISSIONING_INCOMPLETE");

        assertThatThrownBy(() -> cases.attachEvidence(
                draft.id(), CommissioningEvidenceType.SITE_SURVEY, "s3://survey.pdf", "abc", "intruder"
        )).isInstanceOf(CommissioningAccessDeniedException.class);

        assertThatThrownBy(() -> cases.submit(draft.id(), "tech-1"))
                .isInstanceOf(InvalidCommissioningTransitionException.class)
                .hasMessageContaining("Missing required evidence");
    }

    @Test
    void rejectThenRevisionKeepsHistoryAndBlocksActivationUntilApproved() {
        var v1 = openAndSubmit("tech-1", "org-a", "site-1");
        var rejected = cases.reject(v1.id(), "reviewer-1", "meter certificate expired");
        assertThat(rejected.status()).isEqualTo(CommissioningCaseStatus.REJECTED);
        assertThat(gate.evaluate("org-a", "site-1").reasonCode()).isEqualTo("COMMISSIONING_REJECTED");

        assertThatThrownBy(() -> cases.attachEvidence(
                rejected.id(), CommissioningEvidenceType.METER_CALIBRATION, "s3://meter2.pdf", "def", "tech-1"
        )).isInstanceOf(InvalidCommissioningTransitionException.class);

        var v2 = openAndSubmit("tech-1", "org-a", "site-1");
        assertThat(v2.version()).isEqualTo(2);
        assertThat(cases.history("org-a", "site-1", CommissioningActivationGate.DEFAULT_CASE_KEY))
                .extracting(c -> c.version() + ":" + c.status())
                .containsExactly("2:SUBMITTED", "1:REJECTED");

        assertThatThrownBy(() -> cases.approve(v2.id(), "tech-1", NOW.plusSeconds(3600)))
                .isInstanceOf(CommissioningAccessDeniedException.class);

        var approved = cases.approve(v2.id(), "reviewer-1", NOW.plusSeconds(86_400));
        assertThat(approved.status()).isEqualTo(CommissioningCaseStatus.APPROVED);
        assertThat(gate.evaluate("org-a", "site-1").allowed()).isTrue();
    }

    @Test
    void expiredApprovalDeniesActivationAndCrossTenantProbeFails() {
        InMemoryCommissioningCaseStore store = new InMemoryCommissioningCaseStore();
        CommissioningCaseService localCases = new CommissioningCaseService(store, CLOCK);
        CommissioningActivationGate localGate = new CommissioningActivationGate(store, CLOCK);
        var submitted = openAndSubmit(localCases, "tech-2", "org-b", "site-9");
        var approved = localCases.approve(submitted.id(), "reviewer-2", NOW.plusSeconds(10));
        assertThat(approved.status()).isEqualTo(CommissioningCaseStatus.APPROVED);
        assertThat(localGate.evaluate("org-b", "site-9").allowed()).isTrue();

        Clock later = Clock.fixed(NOW.plusSeconds(30), ZoneOffset.UTC);
        CommissioningActivationGate expiredGate = new CommissioningActivationGate(store, later);
        assertThat(expiredGate.evaluate("org-b", "site-9").reasonCode()).isEqualTo("COMMISSIONING_EXPIRED");

        assertThat(localGate.evaluate("org-a", "site-9").reasonCode()).isEqualTo("NO_COMMISSIONING_CASE");
        assertThat(localGate.evaluate("org-b", "site-other").reasonCode()).isEqualTo("NO_COMMISSIONING_CASE");
    }

    private com.voltgrid.station.domain.host.CommissioningCase openAndSubmit(
            String technician, String org, String site
    ) {
        return openAndSubmit(cases, technician, org, site);
    }

    private static com.voltgrid.station.domain.host.CommissioningCase openAndSubmit(
            CommissioningCaseService service, String technician, String org, String site
    ) {
        var draft = service.openDraft(org, site, CommissioningActivationGate.DEFAULT_CASE_KEY,
                new BigDecimal("50.000"), technician);
        for (CommissioningEvidenceType type : CommissioningCaseService.REQUIRED_EVIDENCE) {
            service.attachEvidence(draft.id(), type, "ref://" + type.name().toLowerCase(), "sha", technician);
        }
        return service.submit(draft.id(), technician);
    }
}
