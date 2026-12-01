package com.voltgrid.authorization.application.token;

import com.voltgrid.authorization.application.TokenFingerprintService;
import com.voltgrid.authorization.domain.AuthorizationTokenStatus;
import com.voltgrid.authorization.infrastructure.persistence.AuthorizationTokenAuditEventEntity;
import com.voltgrid.authorization.infrastructure.persistence.AuthorizationTokenAuditEventRepository;
import com.voltgrid.authorization.infrastructure.persistence.AuthorizationTokenEntity;
import com.voltgrid.authorization.infrastructure.persistence.AuthorizationTokenRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * AUTH-01 token lifecycle. Persists fingerprints only; never logs or stores raw RFID.
 */
@Service
public class AuthorizationTokenLifecycleService {

    private final AuthorizationTokenRepository tokenRepository;
    private final AuthorizationTokenAuditEventRepository auditRepository;
    private final TokenFingerprintService fingerprintService;
    private final Clock clock;

    public AuthorizationTokenLifecycleService(
            AuthorizationTokenRepository tokenRepository,
            AuthorizationTokenAuditEventRepository auditRepository,
            TokenFingerprintService fingerprintService,
            Clock clock
    ) {
        this.tokenRepository = tokenRepository;
        this.auditRepository = auditRepository;
        this.fingerprintService = fingerprintService;
        this.clock = clock;
    }

    @Transactional
    public IssuedAuthorizationToken issue(
            String organizationId,
            String rawToken,
            String actorId,
            String displayLabel,
            Instant expiresAt
    ) {
        requireText(organizationId, "organizationId");
        requireText(rawToken, "idToken");
        requireText(actorId, "actorId");
        if (AuthorizationTokenEntity.UNSCOPED_LEGACY_ORGANIZATION.equals(organizationId)) {
            throw new IllegalArgumentException("organizationId must be a real tenant, not legacy quarantine");
        }

        String fingerprint = fingerprintService.fingerprint(rawToken);
        if (tokenRepository.findByTokenFingerprint(fingerprint).isPresent()) {
            throw new IllegalArgumentException("token fingerprint already issued");
        }

        Instant now = clock.instant();
        String suffix = maskSuffix(rawToken);
        AuthorizationTokenEntity entity = new AuthorizationTokenEntity(
                UUID.randomUUID(),
                fingerprint,
                AuthorizationTokenStatus.ACTIVE,
                expiresAt,
                fingerprintService.getActiveKeyVersion(),
                organizationId,
                null,
                null,
                blankToNull(displayLabel),
                suffix,
                null,
                now,
                now
        );

        try {
            tokenRepository.save(entity);
        } catch (DataIntegrityViolationException error) {
            throw new IllegalArgumentException("token fingerprint already issued", error);
        }

        audit(entity, actorId, "ISSUED", "displayLabel=" + nullToEmpty(entity.getDisplayLabel()));
        return new IssuedAuthorizationToken(
                entity.getId(),
                entity.getOrganizationId(),
                entity.getTokenSuffix(),
                entity.getKeyVersion()
        );
    }

    @Transactional
    public AuthorizationTokenEntity assign(
            UUID tokenId,
            String organizationId,
            String actorId,
            String assignedUserId,
            String assignedVehicleId
    ) {
        requireText(organizationId, "organizationId");
        requireText(actorId, "actorId");
        AuthorizationTokenEntity entity = requireOwnedToken(tokenId, organizationId);
        if (entity.getStatus() == AuthorizationTokenStatus.BLOCKED) {
            throw new IllegalStateException("cannot assign a revoked token");
        }

        entity.setAssignedUserId(blankToNull(assignedUserId));
        entity.setAssignedVehicleId(blankToNull(assignedVehicleId));
        entity.setUpdatedAt(clock.instant());
        tokenRepository.save(entity);
        audit(entity, actorId, "ASSIGNED",
                "user=" + nullToEmpty(entity.getAssignedUserId())
                        + ";vehicle=" + nullToEmpty(entity.getAssignedVehicleId()));
        return entity;
    }

    @Transactional
    public AuthorizationTokenEntity revoke(
            UUID tokenId,
            String organizationId,
            String actorId
    ) {
        requireText(organizationId, "organizationId");
        requireText(actorId, "actorId");
        AuthorizationTokenEntity entity = requireOwnedToken(tokenId, organizationId);
        Instant now = clock.instant();
        entity.setStatus(AuthorizationTokenStatus.BLOCKED);
        entity.setRevokedAt(now);
        entity.setUpdatedAt(now);
        tokenRepository.save(entity);
        audit(entity, actorId, "REVOKED", null);
        return entity;
    }

    @Transactional(readOnly = true)
    public List<AuthorizationTokenEntity> listByOrganization(String organizationId) {
        requireText(organizationId, "organizationId");
        if (AuthorizationTokenEntity.UNSCOPED_LEGACY_ORGANIZATION.equals(organizationId)) {
            throw new IllegalArgumentException("organizationId must be a real tenant, not legacy quarantine");
        }
        return tokenRepository.findByOrganizationIdOrderByCreatedAtDesc(organizationId);
    }

    private AuthorizationTokenEntity requireOwnedToken(UUID tokenId, String organizationId) {
        AuthorizationTokenEntity entity = tokenRepository.findById(tokenId)
                .orElseThrow(() -> new IllegalArgumentException("token not found"));
        if (!organizationId.equals(entity.getOrganizationId())) {
            throw new IllegalArgumentException("token not found for organization");
        }
        return entity;
    }

    private void audit(
            AuthorizationTokenEntity entity,
            String actorId,
            String action,
            String detail
    ) {
        auditRepository.save(new AuthorizationTokenAuditEventEntity(
                UUID.randomUUID(),
                entity.getId(),
                entity.getOrganizationId(),
                actorId,
                action,
                entity.getTokenFingerprint(),
                detail,
                clock.instant()
        ));
    }

    static String maskSuffix(String rawToken) {
        String trimmed = rawToken.trim();
        if (trimmed.length() <= 4) {
            return trimmed;
        }
        return trimmed.substring(trimmed.length() - 4);
    }

    private static void requireText(String value, String name) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(name + " is required");
        }
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private static String nullToEmpty(String value) {
        return value == null ? "" : value;
    }
}
