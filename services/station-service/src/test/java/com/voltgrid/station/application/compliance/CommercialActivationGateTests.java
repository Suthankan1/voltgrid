package com.voltgrid.station.application.compliance;

import com.voltgrid.station.domain.compliance.CommercialActivationDecision;
import com.voltgrid.station.infrastructure.persistence.jpa.ComplianceAuthorityRecordEntity;
import com.voltgrid.station.infrastructure.persistence.jpa.ComplianceAuthorityRecordJpaRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CommercialActivationGateTests {

    private static final Instant NOW = Instant.parse("2026-12-01T03:30:00Z");
    private static final Clock CLOCK = Clock.fixed(NOW, ZoneOffset.UTC);

    @Mock
    private ComplianceAuthorityRecordJpaRepository records;

    private CommercialActivationGate gate;
    private CommercialActivationGate verifiedGate;

    @BeforeEach
    void setUp() {
        gate = new CommercialActivationGate(records, new UnverifiedLegalSourceRegistry(), CLOCK);
        verifiedGate = new CommercialActivationGate(
                records,
                sourceId -> Set.of("src_verified").contains(sourceId),
                CLOCK
        );
    }

    @Test
    void deniesWhenNoRecordsExist() {
        when(records.findByOrganizationIdOrderByTypeAndVersionDesc("org_a")).thenReturn(List.of());

        CommercialActivationDecision decision = gate.evaluateOrganization("org_a");

        assertThat(decision.allowed()).isFalse();
        assertThat(decision.reasonCode()).isEqualTo("NO_AUTHORITY_RECORD");
    }

    @Test
    void deniesUnverifiedLegalSourceEvenWhenActive() {
        when(records.findByOrganizationIdOrderByTypeAndVersionDesc("org_a")).thenReturn(List.of(
                record("cpo-1", "CPO_AUTHORITY", "ACTIVE", "src_pucsl_emsp_2026", 1, null),
                record("emsp-1", "EMSP_REGISTRATION", "ACTIVE", "src_pucsl_emsp_2026", 1, null)
        ));

        CommercialActivationDecision decision = gate.evaluateOrganization("org_a");

        assertThat(decision.allowed()).isFalse();
        assertThat(decision.reasonCode()).isEqualTo("LEGAL_SOURCE_UNVERIFIED");
    }

    @Test
    void deniesExpiredAuthority() {
        when(records.findByOrganizationIdOrderByTypeAndVersionDesc("org_a")).thenReturn(List.of(
                record("cpo-1", "CPO_AUTHORITY", "ACTIVE", "src_verified", 1, NOW.minusSeconds(60)),
                record("emsp-1", "EMSP_REGISTRATION", "ACTIVE", "src_verified", 1, null)
        ));

        CommercialActivationDecision decision = verifiedGate.evaluateOrganization("org_a");

        assertThat(decision.allowed()).isFalse();
        assertThat(decision.reasonCode()).isEqualTo("AUTHORITY_EXPIRED");
    }

    @Test
    void deniesRejectedLatestVersion() {
        when(records.findByOrganizationIdOrderByTypeAndVersionDesc("org_a")).thenReturn(List.of(
                record("cpo-2", "CPO_AUTHORITY", "REJECTED", "src_verified", 2, null),
                record("cpo-1", "CPO_AUTHORITY", "ACTIVE", "src_verified", 1, null),
                record("emsp-1", "EMSP_REGISTRATION", "ACTIVE", "src_verified", 1, null)
        ));

        CommercialActivationDecision decision = verifiedGate.evaluateOrganization("org_a");

        assertThat(decision.allowed()).isFalse();
        assertThat(decision.reasonCode()).isEqualTo("AUTHORITY_REJECTED");
    }

    @Test
    void allowsWhenCounselVerifiedActiveAuthoritiesPresent() {
        when(records.findByOrganizationIdOrderByTypeAndVersionDesc("org_a")).thenReturn(List.of(
                record("cpo-1", "CPO_AUTHORITY", "ACTIVE", "src_verified", 1, NOW.plusSeconds(86_400)),
                record("emsp-1", "EMSP_REGISTRATION", "ACTIVE", "src_verified", 1, NOW.plusSeconds(86_400))
        ));

        CommercialActivationDecision decision = verifiedGate.evaluateOrganization("org_a");

        assertThat(decision.allowed()).isTrue();
        assertThat(decision.reasonCode()).isEqualTo("ALLOWED");
    }

    private static ComplianceAuthorityRecordEntity record(
            String id,
            String type,
            String status,
            String legalSourceId,
            int version,
            Instant expiresAt
    ) {
        return new ComplianceAuthorityRecordEntity(
                id,
                "org_a",
                null,
                null,
                type,
                "Synthetic Issuer",
                "evidence://" + id,
                legalSourceId,
                NOW.minusSeconds(3600),
                expiresAt,
                status,
                "reviewer_synthetic",
                version,
                null
        );
    }
}
