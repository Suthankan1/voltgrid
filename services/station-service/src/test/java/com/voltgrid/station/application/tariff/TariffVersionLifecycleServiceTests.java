package com.voltgrid.station.application.tariff;

import com.voltgrid.station.application.security.AdministrativeAuditService;
import com.voltgrid.station.application.security.TenantAccessDeniedException;
import com.voltgrid.station.application.security.TenantAuthorizationService;
import com.voltgrid.station.domain.security.Permission;
import com.voltgrid.station.domain.tariff.TariffComponent;
import com.voltgrid.station.domain.tariff.TariffComponentType;
import com.voltgrid.station.domain.tariff.TariffScope;
import com.voltgrid.station.domain.tariff.TariffStatus;
import com.voltgrid.station.domain.tariff.TariffVersion;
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
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TariffVersionLifecycleServiceTests {

    private static final Instant NOW = Instant.parse("2026-12-01T04:30:00Z");

    @Mock
    private TariffVersionJpaRepository repository;
    @Mock
    private TenantAuthorizationService authorization;
    @Mock
    private AdministrativeAuditService audit;

    private TariffVersionLifecycleService service;
    private final List<TariffVersionEntity> store = new ArrayList<>();

    @BeforeEach
    void setUp() {
        TariffJsonCodec codec = new TariffJsonCodec();
        TariffVersionMapper mapper = new TariffVersionMapper(codec);
        service = new TariffVersionLifecycleService(
                repository,
                mapper,
                authorization,
                audit,
                Clock.fixed(NOW, ZoneOffset.UTC)
        );

        org.mockito.Mockito.lenient().when(repository.findByScopeKey(
                eq("org-1"), eq("ORGANIZATION"), eq(null), eq(null), eq(null)
        )).thenAnswer(invocation -> List.copyOf(store));
        org.mockito.Mockito.lenient().when(repository.save(any(TariffVersionEntity.class)))
                .thenAnswer(invocation -> {
                    TariffVersionEntity entity = invocation.getArgument(0);
                    store.removeIf(existing -> existing.getId().equals(entity.getId()));
                    store.add(entity);
                    return entity;
                });
    }

    @Test
    void publishCreatesImmutableActiveVersion() {
        TariffVersion published = service.publish(
                "org-1",
                TariffScope.ORGANIZATION,
                null,
                null,
                null,
                TariffVersion.DEFAULT_TIMEZONE,
                NOW,
                List.of(new TariffComponent(TariffComponentType.SESSION, new BigDecimal("100.00"), null))
        );

        assertThat(published.status()).isEqualTo(TariffStatus.ACTIVE);
        assertThat(published.version()).isEqualTo(1);
        assertThat(published.currency()).isEqualTo("LKR");
        verify(authorization).assertAuthorized("org-1", Permission.TARIFF_MANAGE);
        verify(audit).recordEvent(
                eq("TARIFF_VERSION_PUBLISH"),
                any(),
                eq("USER"),
                eq("org-1"),
                eq("TARIFF"),
                eq(published.id()),
                eq("PUBLISH"),
                eq("SUCCESS"),
                eq(null),
                any()
        );
    }

    @Test
    void unauthorizedPublishIsDeniedAndAudited() {
        doThrow(TenantAccessDeniedException.of(
                "Organization permission denied",
                "ACCESS_DENIED",
                "org-1",
                "ORGANIZATION",
                "org-1",
                "TARIFF_MANAGE"
        )).when(authorization).assertAuthorized("org-1", Permission.TARIFF_MANAGE);

        assertThatThrownBy(() -> service.publish(
                "org-1",
                TariffScope.ORGANIZATION,
                null,
                null,
                null,
                null,
                NOW,
                List.of(new TariffComponent(TariffComponentType.SESSION, new BigDecimal("100.00"), null))
        )).isInstanceOf(TenantAccessDeniedException.class);

        verify(audit).recordDeniedEvent(
                eq("TARIFF_VERSION_PUBLISH"),
                any(),
                eq("USER"),
                eq("org-1"),
                eq("TARIFF"),
                eq("org-1"),
                eq("PUBLISH"),
                any(),
                eq(null)
        );
        verify(repository, never()).save(any());
    }

    @Test
    void componentMutationIsRejectedAndAudited() {
        assertThatThrownBy(() -> service.rejectComponentMutation("org-1", "tariff_abc"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Immutable");

        verify(audit).recordDeniedEvent(
                eq("TARIFF_VERSION_MUTATE"),
                any(),
                eq("USER"),
                eq("org-1"),
                eq("TARIFF"),
                eq("tariff_abc"),
                eq("MUTATE"),
                any(),
                eq(null)
        );
    }

    @Test
    void publishSupersedesOpenEndedActiveVersion() {
        TariffJsonCodec codec = new TariffJsonCodec();
        TariffVersionEntity existing = new TariffVersionEntity(
                "tariff_old",
                "org-1",
                null,
                null,
                null,
                "ORGANIZATION",
                1,
                "LKR",
                "Asia/Colombo",
                "HALF_UP_SCALE_2",
                NOW.minusSeconds(3600),
                null,
                "ACTIVE",
                codec.writeComponents(List.of(
                        new TariffComponent(TariffComponentType.SESSION, new BigDecimal("50.00"), null)
                )),
                "owner"
        );
        store.add(existing);

        TariffVersion published = service.publish(
                "org-1",
                TariffScope.ORGANIZATION,
                null,
                null,
                null,
                null,
                NOW,
                List.of(new TariffComponent(TariffComponentType.SESSION, new BigDecimal("75.00"), null))
        );

        assertThat(published.version()).isEqualTo(2);
        assertThat(existing.getStatus()).isEqualTo("SUPERSEDED");
        assertThat(existing.getEffectiveTo()).isEqualTo(NOW);

        ArgumentCaptor<TariffVersionEntity> captor = ArgumentCaptor.forClass(TariffVersionEntity.class);
        verify(repository).save(captor.capture());
        assertThat(captor.getValue().getVersion()).isEqualTo(2);
    }
}
