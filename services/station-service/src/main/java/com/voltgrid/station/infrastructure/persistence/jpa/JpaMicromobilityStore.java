package com.voltgrid.station.infrastructure.persistence.jpa;

import com.voltgrid.station.application.micromobility.MicromobilityStore;
import com.voltgrid.station.domain.micromobility.MicromobilityEvseCapability;
import com.voltgrid.station.domain.micromobility.MicromobilityVehicleClass;
import com.voltgrid.station.domain.micromobility.MicromobilityVehicleProfile;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

/**
 * Durable MIC-01 micromobility store on Flyway V47 tables.
 * Battery swap remains {@code BatterySwapMode.DISABLED}.
 */
@Component
public class JpaMicromobilityStore implements MicromobilityStore {

    private final MicromobilityVehicleProfileJpaRepository profileRepository;
    private final MicromobilityEvseCapabilityJpaRepository capabilityRepository;

    public JpaMicromobilityStore(
            MicromobilityVehicleProfileJpaRepository profileRepository,
            MicromobilityEvseCapabilityJpaRepository capabilityRepository
    ) {
        this.profileRepository = profileRepository;
        this.capabilityRepository = capabilityRepository;
    }

    @Override
    @Transactional
    public MicromobilityVehicleProfile saveProfile(MicromobilityVehicleProfile profile) {
        Optional<MicromobilityVehicleProfileEntity> existing = profileRepository.findById(profile.id());
        if (existing.isPresent()) {
            MicromobilityVehicleProfileEntity entity = existing.get();
            entity.replaceMutableState(
                    profile.driverSubjectId(),
                    profile.vehicleClass().name(),
                    profile.connectorType(),
                    profile.batteryCapacityWh(),
                    profile.maxChargeAmps(),
                    profile.status(),
                    profile.updatedAt()
            );
            return toProfile(profileRepository.saveAndFlush(entity));
        }
        return toProfile(profileRepository.saveAndFlush(fromProfile(profile)));
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<MicromobilityVehicleProfile> findProfile(String profileId) {
        return profileRepository.findById(profileId).map(JpaMicromobilityStore::toProfile);
    }

    @Override
    @Transactional
    public MicromobilityEvseCapability saveCapability(MicromobilityEvseCapability capability) {
        Optional<MicromobilityEvseCapabilityEntity> existing = capabilityRepository.findById(capability.id());
        try {
            if (existing.isPresent()) {
                MicromobilityEvseCapabilityEntity entity = existing.get();
                entity.replaceMutableState(
                        capability.supportsCharging(),
                        capability.supportsBatterySwap(),
                        capability.capabilitySource(),
                        capability.verifiedAt(),
                        capability.status()
                );
                return toCapability(capabilityRepository.saveAndFlush(entity));
            }
            return toCapability(capabilityRepository.saveAndFlush(fromCapability(capability)));
        } catch (DataIntegrityViolationException conflict) {
            throw new IllegalArgumentException(
                    "micromobility EVSE capability already exists for station/evse/class/connector",
                    conflict
            );
        }
    }

    @Override
    @Transactional(readOnly = true)
    public List<MicromobilityEvseCapability> listCapabilities(String stationId, int evseId) {
        return capabilityRepository.findByStationIdAndEvseIdAndStatus(stationId, evseId, "ACTIVE").stream()
                .map(JpaMicromobilityStore::toCapability)
                .toList();
    }

    private static MicromobilityVehicleProfile toProfile(MicromobilityVehicleProfileEntity entity) {
        return new MicromobilityVehicleProfile(
                entity.getId(),
                entity.getOrganizationId(),
                entity.getDriverSubjectId(),
                MicromobilityVehicleClass.valueOf(entity.getVehicleClass()),
                entity.getConnectorType(),
                entity.getBatteryCapacityWh(),
                entity.getMaxChargeAmps(),
                entity.getStatus(),
                entity.getCreatedAt(),
                entity.getUpdatedAt()
        );
    }

    private static MicromobilityVehicleProfileEntity fromProfile(MicromobilityVehicleProfile profile) {
        return new MicromobilityVehicleProfileEntity(
                profile.id(),
                profile.organizationId(),
                profile.driverSubjectId(),
                profile.vehicleClass().name(),
                profile.connectorType(),
                profile.batteryCapacityWh(),
                profile.maxChargeAmps(),
                profile.status(),
                profile.createdAt(),
                profile.updatedAt()
        );
    }

    private static MicromobilityEvseCapability toCapability(MicromobilityEvseCapabilityEntity entity) {
        return new MicromobilityEvseCapability(
                entity.getId(),
                entity.getOrganizationId(),
                entity.getStationId(),
                entity.getEvseId(),
                MicromobilityVehicleClass.valueOf(entity.getSupportedVehicleClass()),
                entity.getConnectorType(),
                entity.isSupportsCharging(),
                entity.isSupportsBatterySwap(),
                entity.getCapabilitySource(),
                entity.getVerifiedAt(),
                entity.getStatus(),
                entity.getCreatedAt()
        );
    }

    private static MicromobilityEvseCapabilityEntity fromCapability(MicromobilityEvseCapability capability) {
        return new MicromobilityEvseCapabilityEntity(
                capability.id(),
                capability.organizationId(),
                capability.stationId(),
                capability.evseId(),
                capability.supportedVehicleClass().name(),
                capability.connectorType(),
                capability.supportsCharging(),
                capability.supportsBatterySwap(),
                capability.capabilitySource(),
                capability.verifiedAt(),
                capability.status(),
                capability.createdAt()
        );
    }
}
