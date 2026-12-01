package com.voltgrid.station.application.reconciliation;

import com.voltgrid.station.application.security.TenantAuthorizationService;
import com.voltgrid.station.domain.reconciliation.DiscrepancyType;
import com.voltgrid.station.domain.security.Permission;
import com.voltgrid.station.infrastructure.persistence.jpa.ProviderWebhookInboxEntity;
import com.voltgrid.station.infrastructure.persistence.jpa.ProviderWebhookInboxJpaRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProviderWebhookInboxServiceTests {

    @Mock
    private ProviderWebhookInboxJpaRepository inbox;
    @Mock
    private ReconciliationQueueService reconciliation;
    @Mock
    private TenantAuthorizationService authorization;

    private ProviderWebhookInboxService service;

    @BeforeEach
    void setUp() {
        service = new ProviderWebhookInboxService(
                inbox,
                reconciliation,
                authorization,
                Clock.fixed(Instant.parse("2026-12-01T06:20:00Z"), ZoneOffset.UTC)
        );
    }

    @Test
    void rejectsInvalidSignatureWithoutMovingFunds() {
        when(inbox.findByProviderCodeAndProviderEventId("LOCAL_DISABLED", "evt-1"))
                .thenReturn(Optional.empty());
        when(inbox.save(any())).thenAnswer(inv -> inv.getArgument(0));

        ProviderWebhookInboxEntity saved = service.ingest(
                "org-1",
                "LOCAL_DISABLED",
                "evt-1",
                "PAYMENT",
                "{\"amount\":100}",
                false,
                new BigDecimal("100.00"),
                "LKR"
        );

        assertThat(saved.getProcessingStatus()).isEqualTo("REJECTED");
        verify(authorization).assertAuthorized("org-1", Permission.RECONCILE_MANAGE);
    }

    @Test
    void duplicateEventOpensDiscrepancyAndReturnsExisting() {
        ProviderWebhookInboxEntity existing = new ProviderWebhookInboxEntity(
                "wh_existing", "org-1", "LOCAL_DISABLED", "evt-dup", "PAYMENT",
                "abc", true, "PROCESSED", new BigDecimal("10.00"), "LKR"
        );
        when(inbox.findByProviderCodeAndProviderEventId("LOCAL_DISABLED", "evt-dup"))
                .thenReturn(Optional.of(existing));

        ProviderWebhookInboxEntity result = service.ingest(
                "org-1", "LOCAL_DISABLED", "evt-dup", "PAYMENT", "{}", true,
                new BigDecimal("10.00"), "LKR"
        );

        assertThat(result.getId()).isEqualTo("wh_existing");
        verify(reconciliation).open(
                eq("org-1"),
                eq(DiscrepancyType.DUPLICATE_PROVIDER_EVENT),
                any(),
                any(),
                eq(null),
                eq(null),
                eq(null),
                eq("evt-dup"),
                any()
        );
    }

    @Test
    void currencyMismatchOpensReconciliation() {
        when(inbox.findByProviderCodeAndProviderEventId("LOCAL_DISABLED", "evt-usd"))
                .thenReturn(Optional.empty());
        when(inbox.save(any())).thenAnswer(inv -> inv.getArgument(0));

        ProviderWebhookInboxEntity saved = service.ingest(
                "org-1", "LOCAL_DISABLED", "evt-usd", "PAYMENT", "{}", true,
                new BigDecimal("10.00"), "USD"
        );

        assertThat(saved.getProcessingStatus()).isEqualTo("NEEDS_RECONCILE");
        verify(reconciliation).open(
                eq("org-1"),
                eq(DiscrepancyType.CURRENCY_MISMATCH),
                any(),
                any(),
                eq(null),
                eq(null),
                eq(null),
                eq("evt-usd"),
                any()
        );
    }
}
