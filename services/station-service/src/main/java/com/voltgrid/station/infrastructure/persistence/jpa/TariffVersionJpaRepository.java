package com.voltgrid.station.infrastructure.persistence.jpa;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface TariffVersionJpaRepository extends JpaRepository<TariffVersionEntity, String> {

    @Query("""
            select tariff from TariffVersionEntity tariff
            where tariff.organizationId = :organizationId
            order by tariff.scope asc, tariff.version desc, tariff.effectiveFrom desc
            """)
    List<TariffVersionEntity> findByOrganizationId(@Param("organizationId") String organizationId);

    @Query("""
            select tariff from TariffVersionEntity tariff
            where tariff.organizationId = :organizationId
              and tariff.scope = :scope
              and ((:siteId is null and tariff.siteId is null) or tariff.siteId = :siteId)
              and ((:stationId is null and tariff.stationId is null) or tariff.stationId = :stationId)
              and ((:evseId is null and tariff.evseId is null) or tariff.evseId = :evseId)
            order by tariff.version desc
            """)
    List<TariffVersionEntity> findByScopeKey(
            @Param("organizationId") String organizationId,
            @Param("scope") String scope,
            @Param("siteId") String siteId,
            @Param("stationId") String stationId,
            @Param("evseId") Integer evseId
    );
}
