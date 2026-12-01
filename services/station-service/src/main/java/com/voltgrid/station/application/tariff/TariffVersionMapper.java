package com.voltgrid.station.application.tariff;

import com.voltgrid.station.domain.tariff.RoundingPolicy;
import com.voltgrid.station.domain.tariff.TariffScope;
import com.voltgrid.station.domain.tariff.TariffStatus;
import com.voltgrid.station.domain.tariff.TariffVersion;
import com.voltgrid.station.infrastructure.persistence.jpa.TariffVersionEntity;
import org.springframework.stereotype.Component;

@Component
public class TariffVersionMapper {

    private final TariffJsonCodec codec;

    public TariffVersionMapper(TariffJsonCodec codec) {
        this.codec = codec;
    }

    public TariffVersion toDomain(TariffVersionEntity entity) {
        return new TariffVersion(
                entity.getId(),
                entity.getOrganizationId(),
                entity.getSiteId(),
                entity.getStationId(),
                entity.getEvseId(),
                TariffScope.valueOf(entity.getScope()),
                entity.getVersion(),
                entity.getCurrency(),
                entity.getTimezone(),
                RoundingPolicy.valueOf(entity.getRoundingPolicy()),
                entity.getEffectiveFrom(),
                entity.getEffectiveTo(),
                TariffStatus.valueOf(entity.getStatus()),
                codec.readComponents(entity.getComponentsJson()),
                entity.getCreatedBy(),
                entity.getCreatedAt()
        );
    }

    public TariffVersionEntity toNewEntity(TariffVersion version) {
        return new TariffVersionEntity(
                version.id(),
                version.organizationId(),
                version.siteId(),
                version.stationId(),
                version.evseId(),
                version.scope().name(),
                version.version(),
                version.currency(),
                version.timezone(),
                version.roundingPolicy().name(),
                version.effectiveFrom(),
                version.effectiveTo(),
                version.status().name(),
                codec.writeComponents(version.components()),
                version.createdBy()
        );
    }
}
