package com.voltgrid.station.infrastructure.persistence.jpa;

import com.voltgrid.station.application.fleet.FleetStore;
import com.voltgrid.station.domain.fleet.Fleet;
import com.voltgrid.station.domain.fleet.FleetStatus;
import com.voltgrid.station.domain.fleet.FleetVehicleAssignment;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

/**
 * Durable FLT-01 fleet store on Flyway V37 {@code fleets} / {@code fleet_vehicle_assignments}.
 * Fleet finance views remain {@code FleetFinanceViewMode.DISABLED}.
 */
@Component
public class JpaFleetStore implements FleetStore {

    private final FleetJpaRepository fleetRepository;
    private final FleetVehicleAssignmentJpaRepository assignmentRepository;

    public JpaFleetStore(
            FleetJpaRepository fleetRepository,
            FleetVehicleAssignmentJpaRepository assignmentRepository
    ) {
        this.fleetRepository = fleetRepository;
        this.assignmentRepository = assignmentRepository;
    }

    @Override
    @Transactional
    public Fleet saveFleet(Fleet fleet) {
        Optional<FleetEntity> existing = fleetRepository.findById(fleet.id());
        if (existing.isPresent()) {
            FleetEntity entity = existing.get();
            entity.replaceMutableState(fleet.name(), fleet.status().name(), fleet.updatedAt());
            return toFleet(fleetRepository.saveAndFlush(entity));
        }
        return toFleet(fleetRepository.saveAndFlush(fromFleet(fleet)));
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Fleet> findFleet(String fleetId) {
        return fleetRepository.findById(fleetId).map(JpaFleetStore::toFleet);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Fleet> listFleetsByOrg(String organizationId) {
        return fleetRepository.findByOrganizationIdAndStatusOrderByNameAsc(
                        organizationId,
                        FleetStatus.ACTIVE.name()
                )
                .stream()
                .map(JpaFleetStore::toFleet)
                .toList();
    }

    @Override
    @Transactional
    public FleetVehicleAssignment saveAssignment(FleetVehicleAssignment assignment) {
        Optional<FleetVehicleAssignmentEntity> existing = assignmentRepository.findById(assignment.id());
        if (existing.isPresent()) {
            FleetVehicleAssignmentEntity entity = existing.get();
            entity.replaceMutableState(
                    assignment.driverSubjectId(),
                    assignment.depotId(),
                    assignment.effectiveFrom(),
                    assignment.effectiveTo()
            );
            return toAssignment(assignmentRepository.saveAndFlush(entity));
        }
        return toAssignment(assignmentRepository.saveAndFlush(fromAssignment(assignment)));
    }

    @Override
    @Transactional(readOnly = true)
    public List<FleetVehicleAssignment> listAssignments(String fleetId) {
        return assignmentRepository.findByFleetIdOrderByEffectiveFromDesc(fleetId).stream()
                .map(JpaFleetStore::toAssignment)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<FleetVehicleAssignment> findActiveAssignment(String fleetId, String vehicleId, Instant at) {
        return listAssignments(fleetId).stream()
                .filter(a -> a.vehicleId().equals(vehicleId) && a.isActiveAt(at))
                .findFirst();
    }

    private static Fleet toFleet(FleetEntity entity) {
        return new Fleet(
                entity.getId(),
                entity.getOrganizationId(),
                entity.getName(),
                FleetStatus.valueOf(entity.getStatus()),
                entity.getCreatedAt(),
                entity.getUpdatedAt()
        );
    }

    private static FleetEntity fromFleet(Fleet fleet) {
        return new FleetEntity(
                fleet.id(),
                fleet.organizationId(),
                fleet.name(),
                fleet.status().name(),
                fleet.createdAt(),
                fleet.updatedAt()
        );
    }

    private static FleetVehicleAssignment toAssignment(FleetVehicleAssignmentEntity entity) {
        return new FleetVehicleAssignment(
                entity.getId(),
                entity.getOrganizationId(),
                entity.getFleetId(),
                entity.getVehicleId(),
                entity.getDriverSubjectId(),
                entity.getDepotId(),
                entity.getEffectiveFrom(),
                entity.getEffectiveTo(),
                entity.getCreatedAt()
        );
    }

    private static FleetVehicleAssignmentEntity fromAssignment(FleetVehicleAssignment assignment) {
        return new FleetVehicleAssignmentEntity(
                assignment.id(),
                assignment.organizationId(),
                assignment.fleetId(),
                assignment.vehicleId(),
                assignment.driverSubjectId(),
                assignment.depotId(),
                assignment.effectiveFrom(),
                assignment.effectiveTo(),
                assignment.createdAt()
        );
    }
}
