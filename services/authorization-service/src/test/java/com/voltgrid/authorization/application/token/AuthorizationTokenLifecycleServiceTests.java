package com.voltgrid.authorization.application.token;

import com.voltgrid.authorization.application.AuthorizationDecisionService;
import com.voltgrid.authorization.application.TokenAuthorizationDecision;
import com.voltgrid.authorization.application.TokenFingerprintService;
import com.voltgrid.authorization.domain.AuthorizationTokenStatus;
import com.voltgrid.authorization.infrastructure.persistence.AuthorizationTokenAuditEventRepository;
import com.voltgrid.authorization.infrastructure.persistence.AuthorizationTokenEntity;
import com.voltgrid.authorization.infrastructure.persistence.AuthorizationTokenRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthorizationTokenLifecycleServiceTests {

    // Synthetic HMAC material (≥32 bytes); avoid hex blobs that secret scanners flag.
    private static final String KEY = "voltgrid-authorization-test-hmac-key!!";
    private static final Instant NOW = Instant.parse("2026-12-01T04:30:00Z");

    @Mock
    private AuthorizationTokenRepository tokenRepository;

    @Mock
    private AuthorizationTokenAuditEventRepository auditRepository;

    private TokenFingerprintService fingerprintService;
    private AuthorizationTokenLifecycleService lifecycle;
    private AuthorizationDecisionService decisions;

    @BeforeEach
    void setUp() {
        fingerprintService = new TokenFingerprintService(KEY);
        lifecycle = new AuthorizationTokenLifecycleService(
                tokenRepository,
                auditRepository,
                fingerprintService,
                Clock.fixed(NOW, ZoneOffset.UTC)
        );
        decisions = new AuthorizationDecisionService(tokenRepository, fingerprintService);
    }

    @Test
    void issuesFingerprintOnlyAndAllowsSameOrgAuthorize() {
        when(tokenRepository.findByTokenFingerprint(any())).thenReturn(Optional.empty());
        when(tokenRepository.save(any(AuthorizationTokenEntity.class))).thenAnswer(inv -> inv.getArgument(0));

        var issued = lifecycle.issue("org_ceylon", "RFID-SECRET-ABCD", "actor-1", "Fleet card", null);

        ArgumentCaptor<AuthorizationTokenEntity> saved = ArgumentCaptor.forClass(AuthorizationTokenEntity.class);
        verify(tokenRepository).save(saved.capture());
        AuthorizationTokenEntity entity = saved.getValue();

        assertThat(entity.getTokenFingerprint()).isEqualTo(fingerprintService.fingerprint("RFID-SECRET-ABCD"));
        assertThat(entity.getTokenFingerprint()).doesNotContain("RFID");
        assertThat(entity.getTokenSuffix()).isEqualTo("ABCD");
        assertThat(entity.getOrganizationId()).isEqualTo("org_ceylon");
        assertThat(issued.tokenId()).isEqualTo(entity.getId());

        when(tokenRepository.findByTokenFingerprint(entity.getTokenFingerprint())).thenReturn(Optional.of(entity));
        assertThat(decisions.authorize("STATION-1", "RFID-SECRET-ABCD", "org_ceylon"))
                .isEqualTo(TokenAuthorizationDecision.ALLOWED);
        assertThat(decisions.authorize("STATION-1", "RFID-SECRET-ABCD", "org_other"))
                .isEqualTo(TokenAuthorizationDecision.FOREIGN_ORGANIZATION);
    }

    @Test
    void rejectsDuplicateIssue() {
        when(tokenRepository.findByTokenFingerprint(any()))
                .thenReturn(Optional.of(new AuthorizationTokenEntity(
                        UUID.randomUUID(),
                        "existing",
                        AuthorizationTokenStatus.ACTIVE,
                        null,
                        NOW,
                        NOW
                )));

        assertThatThrownBy(() -> lifecycle.issue("org_ceylon", "RFID-DUP", "actor-1", null, null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("already issued");
    }

    @Test
    void revokeBlocksAuthorize() {
        var entity = new AuthorizationTokenEntity(
                UUID.randomUUID(),
                fingerprintService.fingerprint("RFID-REVOKE"),
                AuthorizationTokenStatus.ACTIVE,
                null,
                "v1",
                "org_ceylon",
                null,
                null,
                null,
                "VOKE",
                null,
                NOW,
                NOW
        );
        when(tokenRepository.findById(entity.getId())).thenReturn(Optional.of(entity));
        when(tokenRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        lifecycle.revoke(entity.getId(), "org_ceylon", "actor-2");

        assertThat(entity.getStatus()).isEqualTo(AuthorizationTokenStatus.BLOCKED);
        assertThat(entity.getRevokedAt()).isEqualTo(NOW);

        when(tokenRepository.findByTokenFingerprint(entity.getTokenFingerprint())).thenReturn(Optional.of(entity));
        assertThat(decisions.authorize("STATION-1", "RFID-REVOKE", "org_ceylon"))
                .isEqualTo(TokenAuthorizationDecision.BLOCKED_TOKEN);
    }

    @Test
    void assignRejectsForeignOrganization() {
        var entity = new AuthorizationTokenEntity(
                UUID.randomUUID(),
                "fp",
                AuthorizationTokenStatus.ACTIVE,
                null,
                "v1",
                "org_ceylon",
                null,
                null,
                null,
                "SUFF",
                null,
                NOW,
                NOW
        );
        when(tokenRepository.findById(entity.getId())).thenReturn(Optional.of(entity));

        assertThatThrownBy(() -> lifecycle.assign(
                entity.getId(), "org_other", "actor", "user-1", null
        )).isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("organization");
    }

    @Test
    void unscopedLegacyDeniedWhenOrganizationProvided() {
        var entity = new AuthorizationTokenEntity(
                UUID.randomUUID(),
                fingerprintService.fingerprint("LEGACY-RFID"),
                AuthorizationTokenStatus.ACTIVE,
                null,
                NOW,
                NOW
        );
        when(tokenRepository.findByTokenFingerprint(entity.getTokenFingerprint())).thenReturn(Optional.of(entity));

        assertThat(decisions.authorize("STATION-1", "LEGACY-RFID", "org_ceylon"))
                .isEqualTo(TokenAuthorizationDecision.FOREIGN_ORGANIZATION);
        assertThat(decisions.authorize("STATION-1", "LEGACY-RFID", null))
                .isEqualTo(TokenAuthorizationDecision.ALLOWED);
    }

    @Test
    void listsOrganizationTokensNewestFirstAndRejectsLegacySentinel() {
        var newer = new AuthorizationTokenEntity(
                UUID.randomUUID(),
                "fp-new",
                AuthorizationTokenStatus.ACTIVE,
                null,
                "v1",
                "org_ceylon",
                null,
                null,
                null,
                "NEW1",
                null,
                NOW,
                NOW
        );
        when(tokenRepository.findByOrganizationIdOrderByCreatedAtDesc("org_ceylon"))
                .thenReturn(java.util.List.of(newer));

        assertThat(lifecycle.listByOrganization("org_ceylon")).containsExactly(newer);
        assertThatThrownBy(() -> lifecycle.listByOrganization(AuthorizationTokenEntity.UNSCOPED_LEGACY_ORGANIZATION))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("legacy");
    }
}
