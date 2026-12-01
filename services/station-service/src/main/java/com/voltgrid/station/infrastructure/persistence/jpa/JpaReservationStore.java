package com.voltgrid.station.infrastructure.persistence.jpa;

import com.voltgrid.station.application.reservation.ReservationConflictException;
import com.voltgrid.station.application.reservation.ReservationStore;
import com.voltgrid.station.domain.reservation.Reservation;
import com.voltgrid.station.domain.reservation.ReservationStatus;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

/**
 * Durable DRV-08 reservation store on Flyway V40 {@code reservations}.
 * Charger-confirmed / OCPI promotion remains DISABLED at {@code ReservationService}.
 */
@Component
public class JpaReservationStore implements ReservationStore {

    private final ReservationJpaRepository repository;

    public JpaReservationStore(ReservationJpaRepository repository) {
        this.repository = repository;
    }

    @Override
    @Transactional
    public Reservation save(Reservation reservation) {
        Optional<ReservationEntity> existing = repository.findById(reservation.id());
        try {
            if (existing.isPresent()) {
                ReservationEntity entity = existing.get();
                entity.replaceMutableState(
                        reservation.status().name(),
                        reservation.expiresAt(),
                        reservation.cancellationReason(),
                        reservation.updatedAt()
                );
                repository.saveAndFlush(entity);
                return reservation;
            }
            repository.saveAndFlush(fromDomain(reservation));
            return reservation;
        } catch (DataIntegrityViolationException conflict) {
            throw new ReservationConflictException(
                    "Overlapping or idempotent reservation conflict on EVSE "
                            + reservation.stationId() + "/" + reservation.evseId(),
                    conflict
            );
        }
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Reservation> findById(String reservationId) {
        return repository.findById(reservationId).map(JpaReservationStore::toDomain);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Reservation> findByIdempotencyKey(String organizationId, String idempotencyKey) {
        return repository.findByOrganizationIdAndIdempotencyKey(organizationId, idempotencyKey)
                .map(JpaReservationStore::toDomain);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Reservation> listByEvse(String organizationId, String stationId, int evseId) {
        return repository.findByOrganizationIdAndStationIdAndEvseIdOrderByWindowStartAsc(
                        organizationId, stationId, evseId)
                .stream()
                .map(JpaReservationStore::toDomain)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<Reservation> listByDriver(String organizationId, String driverSubjectId) {
        return repository.findByOrganizationIdAndDriverSubjectIdOrderByWindowStartDesc(
                        organizationId, driverSubjectId)
                .stream()
                .map(JpaReservationStore::toDomain)
                .toList();
    }

    private static Reservation toDomain(ReservationEntity entity) {
        return new Reservation(
                entity.getId(),
                entity.getOrganizationId(),
                entity.getDriverSubjectId(),
                entity.getStationId(),
                entity.getEvseId(),
                ReservationStatus.valueOf(entity.getStatus()),
                entity.getWindowStart(),
                entity.getWindowEnd(),
                entity.getExpiresAt(),
                entity.getIdempotencyKey(),
                entity.getFeeDisclosure(),
                entity.getCancellationReason(),
                entity.isCapabilityOk(),
                entity.getCreatedAt(),
                entity.getUpdatedAt()
        );
    }

    private static ReservationEntity fromDomain(Reservation reservation) {
        return new ReservationEntity(
                reservation.id(),
                reservation.organizationId(),
                reservation.driverSubjectId(),
                reservation.stationId(),
                reservation.evseId(),
                reservation.status().name(),
                reservation.windowStart(),
                reservation.windowEnd(),
                reservation.expiresAt(),
                reservation.idempotencyKey(),
                reservation.feeDisclosure(),
                reservation.cancellationReason(),
                reservation.capabilityOk(),
                reservation.createdAt(),
                reservation.updatedAt()
        );
    }
}
