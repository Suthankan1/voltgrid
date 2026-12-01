package com.voltgrid.station.application.reconciliation;

import com.voltgrid.station.application.security.TenantAuthorizationService;
import com.voltgrid.station.domain.reconciliation.DiscrepancyType;
import com.voltgrid.station.domain.security.Permission;
import com.voltgrid.station.domain.tariff.TariffVersion;
import com.voltgrid.station.infrastructure.persistence.jpa.ProviderWebhookInboxEntity;
import com.voltgrid.station.infrastructure.persistence.jpa.ProviderWebhookInboxJpaRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Clock;
import java.util.HexFormat;
import java.util.UUID;

/**
 * Idempotent provider webhook inbox. Licensed gateway remains unwired: invalid signatures and
 * currency mismatches never capture funds — they reject or open reconciliation items.
 */
@Service
public class ProviderWebhookInboxService {

    public static final String LOCAL_DISABLED_PROVIDER = "LOCAL_DISABLED";

    private final ProviderWebhookInboxJpaRepository inbox;
    private final ReconciliationQueueService reconciliation;
    private final TenantAuthorizationService authorization;
    private final Clock clock;

    public ProviderWebhookInboxService(
            ProviderWebhookInboxJpaRepository inbox,
            ReconciliationQueueService reconciliation,
            TenantAuthorizationService authorization,
            Clock clock
    ) {
        this.inbox = inbox;
        this.reconciliation = reconciliation;
        this.authorization = authorization;
        this.clock = clock;
    }

    @Transactional
    public ProviderWebhookInboxEntity ingest(
            String organizationId,
            String providerCode,
            String providerEventId,
            String eventType,
            String payload,
            boolean signatureValid,
            BigDecimal amountLkr,
            String currency
    ) {
        authorization.assertAuthorized(organizationId, Permission.RECONCILE_MANAGE);
        if (providerEventId == null || providerEventId.isBlank()) {
            throw new IllegalArgumentException("providerEventId is required");
        }
        String code = providerCode != null && !providerCode.isBlank() ? providerCode : LOCAL_DISABLED_PROVIDER;

        var duplicate = inbox.findByProviderCodeAndProviderEventId(code, providerEventId);
        if (duplicate.isPresent()) {
            reconciliation.open(
                    organizationId,
                    DiscrepancyType.DUPLICATE_PROVIDER_EVENT,
                    amountLkr,
                    amountLkr,
                    null,
                    null,
                    null,
                    providerEventId,
                    "Duplicate provider event ignored: " + providerEventId
            );
            return duplicate.get();
        }

        ProviderWebhookInboxEntity entity = new ProviderWebhookInboxEntity(
                "wh_" + UUID.randomUUID().toString().replace("-", ""),
                organizationId,
                code,
                providerEventId,
                eventType != null ? eventType : "UNKNOWN",
                sha256(payload != null ? payload : ""),
                signatureValid,
                "RECEIVED",
                amountLkr,
                currency
        );
        ProviderWebhookInboxEntity saved = inbox.save(entity);

        if (!signatureValid) {
            saved.markRejected(clock.instant());
            return inbox.save(saved);
        }
        if (currency != null && !TariffVersion.CURRENCY_LKR.equals(currency)) {
            reconciliation.open(
                    organizationId,
                    DiscrepancyType.CURRENCY_MISMATCH,
                    amountLkr,
                    amountLkr,
                    null,
                    null,
                    null,
                    providerEventId,
                    "Currency mismatch: expected LKR observed " + currency
            );
            saved.markNeedsReconcile(clock.instant());
            return inbox.save(saved);
        }

        // No licensed gateway processing — mark processed without moving funds.
        saved.markProcessed(clock.instant());
        return inbox.save(saved);
    }

    static String sha256(String payload) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(payload.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (Exception error) {
            throw new IllegalStateException("Unable to hash webhook payload", error);
        }
    }
}
