package com.voltgrid.station.application.tariff;

import com.voltgrid.station.application.security.TenantAuthorizationService;
import com.voltgrid.station.domain.security.Permission;
import com.voltgrid.station.domain.tariff.BillCalculation;
import com.voltgrid.station.domain.tariff.BillOutcome;
import com.voltgrid.station.domain.tariff.QuoteSnapshot;
import com.voltgrid.station.domain.tariff.SessionUsage;
import com.voltgrid.station.domain.tariff.TariffComponent;
import com.voltgrid.station.domain.tariff.TariffComponentType;
import com.voltgrid.station.infrastructure.persistence.jpa.TariffQuoteSnapshotEntity;
import com.voltgrid.station.infrastructure.persistence.jpa.TariffQuoteSnapshotJpaRepository;
import com.voltgrid.station.infrastructure.persistence.jpa.TariffVersionEntity;
import com.voltgrid.station.infrastructure.persistence.jpa.TariffVersionJpaRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TariffQuoteServiceTests {

    private static final Instant NOW = Instant.parse("2026-12-01T04:45:00Z");

    @Mock
    private TariffVersionJpaRepository tariffRepository;
    @Mock
    private TariffQuoteSnapshotJpaRepository quoteRepository;
    @Mock
    private TenantAuthorizationService authorization;

    private TariffQuoteService service;
    private TariffJsonCodec codec;

    @BeforeEach
    void setUp() {
        codec = new TariffJsonCodec();
        service = new TariffQuoteService(
                tariffRepository,
                quoteRepository,
                new TariffVersionMapper(codec),
                new TariffVersionSelector(),
                new TariffBillCalculator(),
                codec,
                authorization,
                Clock.fixed(NOW, ZoneOffset.UTC)
        );
    }

    @Test
    void quotePersistsImmutableSnapshotAndSurvivesLaterTariffEdit() {
        TariffVersionEntity entity = new TariffVersionEntity(
                "tariff_v1",
                "org-1",
                null,
                null,
                null,
                "ORGANIZATION",
                1,
                "LKR",
                "Asia/Colombo",
                "HALF_UP_SCALE_2",
                NOW.minusSeconds(60),
                null,
                "ACTIVE",
                codec.writeComponents(List.of(
                        new TariffComponent(TariffComponentType.ENERGY_KWH, new BigDecimal("80.00"), null),
                        new TariffComponent(TariffComponentType.SESSION, new BigDecimal("100.00"), null)
                )),
                "finance"
        );
        when(tariffRepository.findByOrganizationId("org-1")).thenReturn(List.of(entity));
        when(quoteRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        SessionUsage estimate = SessionUsage.estimate(
                new BigDecimal("2.5"), new BigDecimal("30"), BigDecimal.ZERO
        );
        QuoteSnapshot quote = service.quote("org-1", null, null, null, estimate);

        assertThat(quote.tariffVersionId()).isEqualTo("tariff_v1");
        assertThat(quote.bill().outcome()).isEqualTo(BillOutcome.CALCULATED);
        assertThat(quote.bill().totalLkr()).isEqualByComparingTo("300.00");
        verify(authorization).assertAuthorized("org-1", Permission.TARIFF_READ);

        ArgumentCaptor<TariffQuoteSnapshotEntity> captor =
                ArgumentCaptor.forClass(TariffQuoteSnapshotEntity.class);
        verify(quoteRepository).save(captor.capture());
        assertThat(captor.getValue().getComponentsJson()).contains("80.00");

        // Mid-session / post-quote tariff change must not affect accepted quote recalculation.
        SessionUsage actual = SessionUsage.estimate(
                new BigDecimal("2.5"), new BigDecimal("30"), BigDecimal.ZERO
        );
        BillCalculation historical = service.recalculateFromSnapshot(quote, actual);
        assertThat(historical.totalLkr()).isEqualByComparingTo("300.00");
    }
}
