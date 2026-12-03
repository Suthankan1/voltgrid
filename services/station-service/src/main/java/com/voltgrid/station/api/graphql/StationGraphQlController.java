package com.voltgrid.station.api.graphql;

import com.voltgrid.station.api.security.SecurityContext;
import com.voltgrid.station.application.AuthorizationClient;
import com.voltgrid.station.application.PageBounds;
import com.voltgrid.station.application.StationConnectorQueryService;
import com.voltgrid.station.application.StationQueryService;
import com.voltgrid.station.application.StationRegistrationService;
import com.voltgrid.station.application.command.DriverRemoteCommandService;
import com.voltgrid.station.application.command.RemoteStationCommandService;
import com.voltgrid.station.application.discovery.StationDiscoveryCatalogService;
import com.voltgrid.station.application.discovery.StationDiscoveryQueryService;
import com.voltgrid.station.application.evse.ConnectorCapabilityValidator;
import com.voltgrid.station.domain.discovery.DiscoveryFilters;
import com.voltgrid.station.domain.discovery.DiscoveryViewport;
import com.voltgrid.station.domain.evse.ConnectorCapability;
import com.voltgrid.station.domain.evse.ConnectorPowerType;
import com.voltgrid.station.application.freshness.ConnectorStatusFreshnessEvaluator;
import com.voltgrid.station.application.security.AdministrativeAuditService;
import com.voltgrid.station.application.security.StationCredentialService;
import com.voltgrid.station.application.security.TenantAuthorizationService;
import com.voltgrid.station.application.site.SiteGeospatialValidator;
import com.voltgrid.station.domain.site.SiteGeospatialCoordinates;
import com.voltgrid.station.messaging.outbox.OutboxQuarantineReplayService;
import com.voltgrid.station.domain.ChargingStation;
import com.voltgrid.station.domain.security.Permission;
import com.voltgrid.station.domain.security.Role;
import com.voltgrid.station.application.security.TenantAccessDeniedException;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import com.voltgrid.station.infrastructure.persistence.jpa.AdministrativeAuditEventEntity;
import com.voltgrid.station.infrastructure.persistence.jpa.OrganizationEntity;
import com.voltgrid.station.infrastructure.persistence.jpa.OrganizationJpaRepository;
import com.voltgrid.station.infrastructure.persistence.jpa.OrganizationMembershipEntity;
import com.voltgrid.station.infrastructure.persistence.jpa.OrganizationMembershipJpaRepository;
import com.voltgrid.station.infrastructure.persistence.jpa.SiteEntity;
import com.voltgrid.station.infrastructure.persistence.jpa.SiteJpaRepository;
import com.voltgrid.station.infrastructure.persistence.jpa.StationConnectorEntity;
import com.voltgrid.station.infrastructure.persistence.jpa.StationConnectorId;
import com.voltgrid.station.infrastructure.persistence.jpa.StationConnectorJpaRepository;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.MutationMapping;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.stereotype.Controller;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Controller
public class StationGraphQlController {

    private final StationQueryService stationQueryService;
    private final StationRegistrationService stationRegistrationService;
    private final StationConnectorQueryService connectorQueryService;
    private final TenantAuthorizationService tenantAuthorizationService;
    private final OrganizationJpaRepository organizationRepository;
    private final SiteJpaRepository siteRepository;
    private final OrganizationMembershipJpaRepository membershipRepository;
    private final StationCredentialService credentialService;
    private final AdministrativeAuditService auditService;
    private final ConnectorStatusFreshnessEvaluator connectorStatusFreshnessEvaluator;
    private final Clock clock;
    private final RemoteStationCommandService remoteStationCommandService;
    private final OutboxQuarantineReplayService outboxQuarantineReplayService;
    private final AuthorizationClient authorizationClient;
    private final DriverRemoteCommandService driverRemoteCommandService;
    private final StationDiscoveryCatalogService discoveryCatalogService;
    private final StationDiscoveryQueryService discoveryQueryService;
    private final SiteGeospatialValidator siteGeospatialValidator;
    private final StationConnectorJpaRepository stationConnectorRepository;
    private final ConnectorCapabilityValidator connectorCapabilityValidator;

    public StationGraphQlController(
            StationQueryService stationQueryService,
            StationRegistrationService stationRegistrationService,
            StationConnectorQueryService connectorQueryService,
            TenantAuthorizationService tenantAuthorizationService,
            OrganizationJpaRepository organizationRepository,
            SiteJpaRepository siteRepository,
            OrganizationMembershipJpaRepository membershipRepository,
            StationCredentialService credentialService,
            AdministrativeAuditService auditService,
            ConnectorStatusFreshnessEvaluator connectorStatusFreshnessEvaluator,
            Clock clock,
            RemoteStationCommandService remoteStationCommandService,
            OutboxQuarantineReplayService outboxQuarantineReplayService,
            @Autowired(required = false) AuthorizationClient authorizationClient,
            DriverRemoteCommandService driverRemoteCommandService,
            StationDiscoveryCatalogService discoveryCatalogService,
            StationDiscoveryQueryService discoveryQueryService,
            SiteGeospatialValidator siteGeospatialValidator,
            StationConnectorJpaRepository stationConnectorRepository,
            ConnectorCapabilityValidator connectorCapabilityValidator
    ) {
        this.stationQueryService = stationQueryService;
        this.stationRegistrationService = stationRegistrationService;
        this.connectorQueryService = connectorQueryService;
        this.tenantAuthorizationService = tenantAuthorizationService;
        this.organizationRepository = organizationRepository;
        this.siteRepository = siteRepository;
        this.membershipRepository = membershipRepository;
        this.credentialService = credentialService;
        this.auditService = auditService;
        this.connectorStatusFreshnessEvaluator = connectorStatusFreshnessEvaluator;
        this.clock = clock;
        this.remoteStationCommandService = remoteStationCommandService;
        this.outboxQuarantineReplayService = outboxQuarantineReplayService;
        this.authorizationClient = authorizationClient;
        this.driverRemoteCommandService = driverRemoteCommandService;
        this.discoveryCatalogService = discoveryCatalogService;
        this.discoveryQueryService = discoveryQueryService;
        this.siteGeospatialValidator = siteGeospatialValidator;
        this.stationConnectorRepository = stationConnectorRepository;
        this.connectorCapabilityValidator = connectorCapabilityValidator;
    }

    @QueryMapping
    public List<ChargingStation> stations(
            @Argument String organizationId,
            @Argument Integer page,
            @Argument Integer size
    ) {
        String org = tenantAuthorizationService.resolveAuthorizedOrganizationId(organizationId);
        tenantAuthorizationService.assertAuthorized(org, Permission.STATION_READ);

        var pageable = PageBounds.resolve(page, size);
        return stationQueryService.findByOrganizationId(
                org,
                pageable.getPageNumber(),
                pageable.getPageSize()
        );
    }

    public List<ChargingStation> stations(String organizationId) {
        return stations(organizationId, null, null);
    }

    @QueryMapping
    public ChargingStation station(@Argument String id, @Argument String organizationId) {
        String org = tenantAuthorizationService.resolveAuthorizedOrganizationId(organizationId);
        tenantAuthorizationService.assertAuthorized(org, Permission.STATION_READ);
        return stationQueryService.findByIdAndOrganizationId(id, org)
                .orElse(null);
    }

    @MutationMapping
    @Transactional
    public ChargingStation registerStation(@Argument @Valid RegisterStationInput input) {
        String org = tenantAuthorizationService.resolveAuthorizedOrganizationId(input.organizationId());
        tenantAuthorizationService.assertAuthorized(org, Permission.STATION_REGISTER);

        if (input.siteId() != null && siteRepository.findById(input.siteId())
                .filter(site -> site.getOrganizationId().equals(org) && "ACTIVE".equals(site.getStatus())).isEmpty()) {
            throw new TenantAccessDeniedException("Active site access required");
        }
        var station = stationRegistrationService.register(
                input.id(),
                input.name(),
                org,
                input.siteId()
        );

        var user = SecurityContext.get();
        auditService.recordEvent(
                "STATION_REGISTERED",
                user != null ? user.userId() : "SYSTEM",
                "USER",
                org,
                "STATION",
                station.id(),
                "REGISTER",
                "SUCCESS",
                null,
                AdministrativeAuditService.metadata(Map.of("stationId", station.id()))
        );

        return station;
    }

    @MutationMapping
    @Transactional
    public ChargingStation mapStation(@Argument @Valid MapStationInput input) {
        String org = tenantAuthorizationService.resolveAuthorizedOrganizationId(input.organizationId());
        tenantAuthorizationService.assertAuthorized(org, Permission.STATION_REGISTER);

        var existing = stationQueryService.findById(input.stationId())
                .orElseThrow(() -> new IllegalArgumentException("Station not found: " + input.stationId()));

        if (input.siteId() != null && siteRepository.findById(input.siteId())
                .filter(site -> site.getOrganizationId().equals(org) && "ACTIVE".equals(site.getStatus())).isEmpty()) {
            throw new TenantAccessDeniedException("Active site access required in organization " + org);
        }

        if (existing.organizationId() != null && !existing.organizationId().equals(org)) {
            var user = SecurityContext.get();
            if (user == null || !user.roles().contains(Role.PLATFORM_ADMIN.name())) {
                throw new TenantAccessDeniedException("Reassigning station from another organization requires platform admin");
            }
        }

        var mappedStation = stationRegistrationService.mapStation(input.stationId(), org, input.siteId());

        var user = SecurityContext.get();
        auditService.recordEvent(
                "STATION_MAPPED",
                user != null ? user.userId() : "SYSTEM",
                "USER",
                org,
                "STATION",
                mappedStation.id(),
                "MAP",
                "SUCCESS",
                null,
                AdministrativeAuditService.metadata(Map.of(
                        "stationId", mappedStation.id(),
                        "previousOrganizationId", existing.organizationId() != null ? existing.organizationId() : "NONE",
                        "siteId", input.siteId() != null ? input.siteId() : "NONE"
                ))
        );

        return mappedStation;
    }

    @QueryMapping
    public List<StationConnectorView> stationConnectors(@Argument String stationId) {
        if (station(stationId, null) == null) {
            return List.of();
        }
        var now = clock.instant();
        return connectorQueryService.findByStationId(stationId)
                .stream()
                .map(connector -> StationConnectorView.from(
                        connector,
                        connectorStatusFreshnessEvaluator,
                        now
                ))
                .toList();
    }

    // --- Multi-Tenant Organization & Site Management ---

    @QueryMapping
    public List<OrganizationEntity> organizations(@Argument Integer page, @Argument Integer size) {
        var user = SecurityContext.get();
        if (user == null) {
            throw new TenantAccessDeniedException("Authentication required");
        }
        Pageable pageable = PageBounds.resolve(page, size);
        if (user.roles().contains(Role.PLATFORM_ADMIN.name())) {
            return organizationRepository.findAllByOrderByIdAsc(pageable);
        }
        // Cap the membership probe used to resolve organization IDs, then page ACTIVE orgs.
        var membershipOrgIds = membershipRepository
                .findByUserIdOrderByIdAsc(
                        user.userId(),
                        PageRequest.of(0, PageBounds.MAX_UNPAGINATED_LIMIT)
                )
                .stream()
                .filter(membership -> "ACTIVE".equals(membership.getStatus()))
                .map(OrganizationMembershipEntity::getOrganizationId)
                .distinct()
                .toList();
        if (membershipOrgIds.isEmpty()) {
            return List.of();
        }
        return organizationRepository.findByIdInAndStatusOrderByIdAsc(membershipOrgIds, "ACTIVE", pageable);
    }

    public List<OrganizationEntity> organizations() {
        return organizations(null, null);
    }

    @QueryMapping
    public OrganizationEntity organization(@Argument String id) {
        tenantAuthorizationService.assertAuthorized(id, Permission.ORG_READ);
        return organizationRepository.findById(id).orElse(null);
    }

    @QueryMapping
    public List<SiteEntity> sites(
            @Argument String organizationId,
            @Argument Integer page,
            @Argument Integer size
    ) {
        tenantAuthorizationService.assertAuthorized(organizationId, Permission.SITE_READ);
        return siteRepository.findByOrganizationIdOrderByIdAsc(
                organizationId,
                PageBounds.resolve(page, size)
        );
    }

    public List<SiteEntity> sites(String organizationId) {
        return sites(organizationId, null, null);
    }

    @QueryMapping
    public List<OrganizationMembershipEntity> organizationMembers(
            @Argument String organizationId,
            @Argument Integer page,
            @Argument Integer size
    ) {
        tenantAuthorizationService.assertAuthorized(organizationId, Permission.MEMBER_READ);
        return membershipRepository.findByOrganizationIdOrderByIdAsc(
                organizationId,
                PageBounds.resolve(page, size)
        );
    }

    public List<OrganizationMembershipEntity> organizationMembers(String organizationId) {
        return organizationMembers(organizationId, null, null);
    }

    @MutationMapping
    @Transactional
    public OrganizationEntity createOrganization(@Argument @Valid CreateOrganizationInput input) {
        var user = SecurityContext.get();
        if (user == null || !user.roles().contains(Role.PLATFORM_ADMIN.name())) {
            throw new TenantAccessDeniedException("Platform administration permission required");
        }
        if (organizationRepository.insertOrganization(input.id(), input.name()) != 1) {
            throw new IllegalArgumentException("Organization already exists");
        }
        var org = organizationRepository.findById(input.id()).orElseThrow();

        // Auto-assign creator as ORG_OWNER
        if (user != null) {
            var membership = new OrganizationMembershipEntity(
                    "mem_" + UUID.randomUUID().toString().replace("-", "").substring(0, 16),
                    org.getId(),
                    user.userId(),
                    user.email() != null ? user.email() : user.userId() + "@voltgrid.lk",
                    "ORG_OWNER",
                    "ACTIVE"
            );
            membershipRepository.save(membership);
        }

        auditService.recordEvent(
                "ORGANIZATION_CREATED",
                user != null ? user.userId() : "SYSTEM",
                "USER",
                org.getId(),
                "ORGANIZATION",
                org.getId(),
                "CREATE",
                "SUCCESS",
                null,
                null
        );

        return org;
    }

    @MutationMapping
    @Transactional
    public SiteEntity createSite(@Argument @Valid CreateSiteInput input) {
        tenantAuthorizationService.assertAuthorized(input.organizationId(), Permission.SITE_MANAGE);
        if (siteRepository.insertSite(input.id(), input.organizationId(), input.name()) != 1) {
            throw new IllegalArgumentException("Site already exists");
        }
        var site = siteRepository.findById(input.id()).orElseThrow();

        var user = SecurityContext.get();
        auditService.recordEvent(
                "SITE_CREATED",
                user != null ? user.userId() : "SYSTEM",
                "USER",
                input.organizationId(),
                "SITE",
                site.getId(),
                "CREATE",
                "SUCCESS",
                null,
                null
        );

        return site;
    }

    /**
     * CORE-02 host/operator geospatial update. Unknown stays unknown (both lat/lng null).
     * Never invents coordinates; optimistic concurrency via expectedMetadataVersion.
     */
    @MutationMapping
    @Transactional
    public SiteEntity updateSiteGeospatial(@Argument @Valid UpdateSiteGeospatialInput input) {
        String org = tenantAuthorizationService.resolveAuthorizedOrganizationId(input.organizationId());
        tenantAuthorizationService.assertAuthorized(org, Permission.SITE_MANAGE);

        var site = siteRepository.findById(input.siteId())
                .orElseThrow(() -> new IllegalArgumentException("Site not found: " + input.siteId()));
        if (!org.equals(site.getOrganizationId())) {
            throw new TenantAccessDeniedException("Site not found or access denied: " + input.siteId());
        }
        if (site.getMetadataVersion() != input.expectedMetadataVersion()) {
            throw new IllegalArgumentException(
                    "Site metadata version mismatch: expected "
                            + input.expectedMetadataVersion()
                            + " but was "
                            + site.getMetadataVersion()
            );
        }

        java.math.BigDecimal latitude = input.latitude() == null ? null : java.math.BigDecimal.valueOf(input.latitude());
        java.math.BigDecimal longitude = input.longitude() == null ? null : java.math.BigDecimal.valueOf(input.longitude());
        siteGeospatialValidator.validate(new SiteGeospatialCoordinates(latitude, longitude));

        String accessibility = blankToNull(input.accessibilityStatus());
        if (accessibility == null) {
            accessibility = site.getAccessibilityStatus() == null ? "UNKNOWN" : site.getAccessibilityStatus();
        }
        Instant verifiedAt = (latitude != null && longitude != null) ? clock.instant() : null;
        String coordinateSource = blankToNull(input.coordinateSource());
        if (latitude == null && longitude == null) {
            coordinateSource = null;
            verifiedAt = null;
        } else if (coordinateSource == null) {
            coordinateSource = "MANUAL";
        }

        site.replaceGeospatialMetadata(
                latitude,
                longitude,
                coordinateSource,
                verifiedAt,
                blankToNull(input.timezone()),
                blankToNull(input.entranceInstructions()),
                blankToNull(input.amenitiesJson()),
                accessibility,
                site.getMetadataVersion() + 1
        );
        siteRepository.save(site);

        var user = SecurityContext.get();
        auditService.recordEvent(
                "SITE_GEOSPATIAL_UPDATED",
                user != null ? user.userId() : "SYSTEM",
                "USER",
                org,
                "SITE",
                site.getId(),
                "UPDATE",
                "SUCCESS",
                null,
                null
        );
        return site;
    }

    /**
     * CORE-03 operator/host connector capability update.
     * Null ratings stay unknown; optimistic concurrency via expectedCapabilityVersion.
     * Does not invent supported commands or enable live hardware gates.
     */
    @MutationMapping
    @Transactional
    public StationConnectorView updateConnectorCapability(@Argument @Valid UpdateConnectorCapabilityInput input) {
        String org = tenantAuthorizationService.resolveAuthorizedOrganizationId(input.organizationId());
        tenantAuthorizationService.assertAuthorized(org, Permission.STATION_MANAGE);

        var station = stationQueryService.findById(input.stationId())
                .orElseThrow(() -> new IllegalArgumentException("Station not found: " + input.stationId()));
        if (station.organizationId() == null || !org.equals(station.organizationId())) {
            throw new TenantAccessDeniedException("Station not found or access denied: " + input.stationId());
        }

        StationConnectorId id = new StationConnectorId(
                input.stationId(),
                input.evseId(),
                input.connectorId()
        );
        StationConnectorEntity entity = stationConnectorRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Connector not found: " + input.stationId() + "/" + input.evseId() + "/" + input.connectorId()
                ));
        if (entity.getCapabilityVersion() != input.expectedCapabilityVersion()) {
            throw new IllegalArgumentException(
                    "Connector capability version mismatch: expected "
                            + input.expectedCapabilityVersion()
                            + " but was "
                            + entity.getCapabilityVersion()
            );
        }

        BigDecimal ratedCurrent = input.ratedCurrentAmps() == null
                ? null
                : BigDecimal.valueOf(input.ratedCurrentAmps());
        BigDecimal ratedPower = input.ratedPowerKw() == null
                ? null
                : BigDecimal.valueOf(input.ratedPowerKw());
        String connectorStandard = blankToNull(input.connectorStandard());
        String powerTypeRaw = blankToNull(input.powerType());
        ConnectorPowerType powerType = null;
        if (powerTypeRaw != null) {
            try {
                powerType = ConnectorPowerType.valueOf(powerTypeRaw.toUpperCase());
            } catch (IllegalArgumentException ex) {
                throw new IllegalArgumentException("Unsupported powerType: " + input.powerType());
            }
        }
        String supportedCommandsJson = blankToNull(input.supportedCommandsJson());
        connectorCapabilityValidator.validate(new ConnectorCapability(
                connectorStandard,
                powerType,
                ratedCurrent,
                ratedPower,
                supportedCommandsJson
        ));

        String capabilitySource = blankToNull(input.capabilitySource());
        Instant verifiedAt = null;
        boolean fullyUnknown = connectorStandard == null
                && powerType == null
                && ratedCurrent == null
                && ratedPower == null
                && supportedCommandsJson == null;
        if (fullyUnknown) {
            capabilitySource = null;
        } else {
            if (capabilitySource == null) {
                capabilitySource = "MANUAL";
            }
            verifiedAt = clock.instant();
        }

        entity.applyCapability(
                connectorStandard,
                powerType == null ? null : powerType.name(),
                ratedCurrent,
                ratedPower,
                supportedCommandsJson,
                capabilitySource,
                verifiedAt,
                entity.getCapabilityVersion() + 1
        );
        stationConnectorRepository.save(entity);

        var user = SecurityContext.get();
        auditService.recordEvent(
                "CONNECTOR_CAPABILITY_UPDATED",
                user != null ? user.userId() : "SYSTEM",
                "USER",
                org,
                "CONNECTOR",
                input.stationId() + "/" + input.evseId() + "/" + input.connectorId(),
                "UPDATE",
                "SUCCESS",
                null,
                null
        );

        return StationConnectorView.from(
                new com.voltgrid.station.domain.StationConnector(
                        entity.getId().getStationId(),
                        entity.getId().getEvseId(),
                        entity.getId().getConnectorId(),
                        entity.getStatus(),
                        entity.getStatusUpdatedAt(),
                        entity.getConnectorStandard(),
                        entity.getPowerType(),
                        entity.getRatedCurrentAmps(),
                        entity.getRatedPowerKw(),
                        entity.getSupportedCommandsJson(),
                        entity.getCapabilitySource(),
                        entity.getCapabilityVerifiedAt(),
                        entity.getCapabilityVersion()
                ),
                connectorStatusFreshnessEvaluator,
                clock.instant()
        );
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    @MutationMapping
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public OrganizationMembershipEntity inviteMember(@Argument @Valid InviteMemberInput input) {
        authorizeMembershipUpdate(input.organizationId());

        var membership = new OrganizationMembershipEntity(
                "mem_" + UUID.randomUUID().toString().replace("-", "").substring(0, 16),
                input.organizationId(),
                input.userId(),
                input.userEmail(),
                organizationRole(input.role()).name(),
                "ACTIVE"
        );
        membershipRepository.save(membership);

        var user = SecurityContext.get();
        auditService.recordEvent(
                "MEMBERSHIP_GRANTED",
                user != null ? user.userId() : "SYSTEM",
                "USER",
                input.organizationId(),
                "MEMBERSHIP",
                membership.getId(),
                "GRANT_ROLE",
                "SUCCESS",
                null,
                AdministrativeAuditService.metadata(Map.of("userId", input.userId(), "role", input.role()))
        );

        return membership;
    }

    @MutationMapping
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public OrganizationMembershipEntity updateMemberRole(
            @Argument String organizationId,
            @Argument String userId,
            @Argument String role
    ) {
        authorizeMembershipUpdate(organizationId);

        var membership = membershipRepository.findByOrganizationIdAndUserId(organizationId, userId)
                .orElseThrow(() -> new IllegalArgumentException("Membership not found for user: " + userId));

        var newRole = organizationRole(role);
        if (newRole != Role.ORG_OWNER) {
            assertRemainingOwner(membership);
        }
        membership.setRole(newRole.name());
        membershipRepository.save(membership);

        var user = SecurityContext.get();
        auditService.recordEvent(
                "MEMBERSHIP_ROLE_UPDATED",
                user != null ? user.userId() : "SYSTEM",
                "USER",
                organizationId,
                "MEMBERSHIP",
                membership.getId(),
                "UPDATE_ROLE",
                "SUCCESS",
                null,
                AdministrativeAuditService.metadata(Map.of("userId", userId, "newRole", role))
        );

        return membership;
    }

    @MutationMapping
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public boolean revokeMember(@Argument String organizationId, @Argument String userId) {
        authorizeMembershipUpdate(organizationId);

        var membershipOpt = membershipRepository.findByOrganizationIdAndUserId(organizationId, userId);
        if (membershipOpt.isPresent()) {
            var membership = membershipOpt.get();
            assertRemainingOwner(membership);
            membership.setStatus("REVOKED");
            membershipRepository.save(membership);

            var user = SecurityContext.get();
            auditService.recordEvent(
                    "MEMBERSHIP_REVOKED",
                    user != null ? user.userId() : "SYSTEM",
                    "USER",
                    organizationId,
                    "MEMBERSHIP",
                    membership.getId(),
                    "REVOKE",
                    "SUCCESS",
                    null,
                    AdministrativeAuditService.metadata(Map.of("userId", userId))
            );
            return true;
        }
        return false;
    }

    private void authorizeMembershipUpdate(String organizationId) {
        // Serialize membership changes before reading the caller's role or counting owners.
        organizationRepository.lockForMembershipUpdate(organizationId)
                .orElseThrow(() -> TenantAccessDeniedException.of(
                        "Organization permission denied",
                        "MEMBERSHIP_DENIED",
                        organizationId,
                        "ORGANIZATION",
                        organizationId,
                        "MEMBER_MANAGE"
                ));
        tenantAuthorizationService.assertAuthorized(organizationId, Permission.MEMBER_MANAGE);
    }

    private void assertRemainingOwner(OrganizationMembershipEntity membership) {
        if ("ACTIVE".equals(membership.getStatus()) && Role.ORG_OWNER.name().equals(membership.getRole())
                && membershipRepository.countByOrganizationIdAndRoleAndStatus(
                        membership.getOrganizationId(), Role.ORG_OWNER.name(), "ACTIVE") <= 1) {
            throw TenantAccessDeniedException.of(
                    "An organization must retain an active owner",
                    "MEMBERSHIP_DENIED",
                    membership.getOrganizationId(),
                    "MEMBERSHIP",
                    membership.getUserId(),
                    "PROTECT_OWNER"
            );
        }
    }

    private static Role organizationRole(String value) {
        if (value == null) {
            throw TenantAccessDeniedException.of(
                    "Invalid organization role",
                    "MEMBERSHIP_DENIED",
                    null,
                    "MEMBERSHIP",
                    null,
                    "UPDATE_ROLE"
            );
        }
        try {
            Role role = Role.valueOf(value);
            if (role != Role.PLATFORM_ADMIN) return role;
        } catch (IllegalArgumentException ignored) {
            // Unknown roles are rejected with the same response.
        }
        throw TenantAccessDeniedException.of(
                "Invalid organization role",
                "MEMBERSHIP_DENIED",
                null,
                "MEMBERSHIP",
                null,
                "UPDATE_ROLE"
        );
    }

    // --- Station Credential Management ---

    @MutationMapping
    public StationCredentialPayload provisionStationCredential(@Argument @Valid ProvisionCredentialInput input) {
        var station = stationQueryService.findById(input.stationId())
                .orElseThrow(() -> new IllegalArgumentException("Station not found: " + input.stationId()));

        tenantAuthorizationService.assertAuthorized(station.organizationId(), Permission.CREDENTIAL_PROVISION);

        var user = SecurityContext.get();
        var cred = credentialService.provisionCredential(
                station.id(),
                input.password(),
                user != null ? user.userId() : "SYSTEM",
                station.organizationId()
        );

        return new StationCredentialPayload(
                cred.getId(),
                cred.getStationId(),
                cred.getCredentialType(),
                cred.getStatus(),
                cred.getCreatedAt().toString()
        );
    }

    @MutationMapping
    public StationCredentialPayload rotateStationCredential(@Argument @Valid RotateCredentialInput input) {
        var station = stationQueryService.findById(input.stationId())
                .orElseThrow(() -> new IllegalArgumentException("Station not found: " + input.stationId()));

        tenantAuthorizationService.assertAuthorized(station.organizationId(), Permission.CREDENTIAL_ROTATE);

        var user = SecurityContext.get();
        var cred = credentialService.rotateCredential(
                station.id(),
                input.newPassword(),
                user != null ? user.userId() : "SYSTEM",
                station.organizationId()
        );

        return new StationCredentialPayload(
                cred.getId(),
                cred.getStationId(),
                cred.getCredentialType(),
                cred.getStatus(),
                cred.getCreatedAt().toString()
        );
    }

    @MutationMapping
    public boolean revokeStationCredential(@Argument String stationId) {
        var station = stationQueryService.findById(stationId)
                .orElseThrow(() -> new IllegalArgumentException("Station not found: " + stationId));

        tenantAuthorizationService.assertAuthorized(station.organizationId(), Permission.CREDENTIAL_REVOKE);

        var user = SecurityContext.get();
        return credentialService.revokeCredential(
                station.id(),
                user != null ? user.userId() : "SYSTEM",
                station.organizationId()
        );
    }

    @MutationMapping
    public boolean requeueQuarantinedOutboxEvent(@Argument String eventId) {
        return outboxQuarantineReplayService.requeueQuarantinedEvent(UUID.fromString(eventId));
    }

    // --- AUTH-01 RFID/token product surface ---

    @QueryMapping
    public List<AuthorizationToken> authorizationTokens(@Argument String organizationId) {
        String org = tenantAuthorizationService.resolveAuthorizedOrganizationId(organizationId);
        tenantAuthorizationService.assertAuthorized(org, Permission.TOKEN_MANAGE);
        return requireAuthorizationClient().listTokens(org).stream()
                .map(AuthorizationToken::from)
                .toList();
    }

    // --- DRV-02 list discovery product surface ---

    @QueryMapping
    public DiscoveredSitePageView discoverSites(@Argument @Valid DiscoverSitesInput input) {
        String org = tenantAuthorizationService.resolveAuthorizedOrganizationId(input.organizationId());
        tenantAuthorizationService.assertAuthorized(org, Permission.STATION_READ);

        DiscoveryViewport viewport = new DiscoveryViewport(
                java.math.BigDecimal.valueOf(input.southLat()),
                java.math.BigDecimal.valueOf(input.westLng()),
                java.math.BigDecimal.valueOf(input.northLat()),
                java.math.BigDecimal.valueOf(input.eastLng())
        );
        DiscoveryFilters filters = new DiscoveryFilters(
                blankToNull(input.powerType()),
                blankToNull(input.connectorStandard()),
                blankToNull(input.accessibilityStatus()),
                Boolean.TRUE.equals(input.requireDefinitiveAvailability()),
                input.minRatedPowerKw() == null ? null : java.math.BigDecimal.valueOf(input.minRatedPowerKw())
        );
        int page = PageBounds.requirePage(input.page() == null ? 0 : input.page());
        int size = input.size() == null
                ? PageBounds.DEFAULT_PAGE_SIZE
                : PageBounds.requirePageSize(input.size());

        var candidates = discoveryCatalogService.listCandidates(org);
        var result = discoveryQueryService.discover(candidates, viewport, filters, page, size);
        String mapMode = discoveryQueryService.mapProviderMode().name();
        return new DiscoveredSitePageView(
                result.content().stream().map(site -> DiscoveredSiteView.from(site, mapMode)).toList(),
                result.page(),
                result.size(),
                result.totalElements(),
                result.totalPages(),
                result.hasNext(),
                mapMode
        );
    }

    @MutationMapping
    public IssuedAuthorizationToken issueAuthorizationToken(
            @Argument @Valid IssueAuthorizationTokenInput input
    ) {
        String org = tenantAuthorizationService.resolveAuthorizedOrganizationId(input.organizationId());
        tenantAuthorizationService.assertAuthorized(org, Permission.TOKEN_MANAGE);
        var user = SecurityContext.get();
        String actorId = user != null ? user.userId() : "SYSTEM";
        var issued = requireAuthorizationClient().issueToken(
                org,
                input.idToken(),
                actorId,
                input.displayLabel(),
                input.expiresAt()
        );
        auditService.recordEvent(
                "AUTHORIZATION_TOKEN_ISSUED",
                actorId,
                "USER",
                org,
                "AUTHORIZATION_TOKEN",
                issued.tokenId(),
                "ISSUE",
                "SUCCESS",
                null,
                AdministrativeAuditService.metadata(Map.of(
                        "tokenSuffix", issued.tokenSuffix() == null ? "" : issued.tokenSuffix(),
                        "keyVersion", issued.keyVersion() == null ? "" : issued.keyVersion()
                ))
        );
        return IssuedAuthorizationToken.from(issued);
    }

    @MutationMapping
    public AuthorizationToken assignAuthorizationToken(
            @Argument @Valid AssignAuthorizationTokenInput input
    ) {
        String org = tenantAuthorizationService.resolveAuthorizedOrganizationId(input.organizationId());
        tenantAuthorizationService.assertAuthorized(org, Permission.TOKEN_MANAGE);
        var user = SecurityContext.get();
        String actorId = user != null ? user.userId() : "SYSTEM";
        var assigned = requireAuthorizationClient().assignToken(
                input.tokenId(),
                org,
                actorId,
                input.assignedUserId(),
                input.assignedVehicleId()
        );
        auditService.recordEvent(
                "AUTHORIZATION_TOKEN_ASSIGNED",
                actorId,
                "USER",
                org,
                "AUTHORIZATION_TOKEN",
                assigned.tokenId(),
                "ASSIGN",
                "SUCCESS",
                null,
                AdministrativeAuditService.metadata(Map.of(
                        "assignedUserId", assigned.assignedUserId() == null ? "" : assigned.assignedUserId(),
                        "assignedVehicleId", assigned.assignedVehicleId() == null ? "" : assigned.assignedVehicleId()
                ))
        );
        return AuthorizationToken.from(assigned);
    }

    @MutationMapping
    public boolean revokeAuthorizationToken(@Argument @Valid RevokeAuthorizationTokenInput input) {
        String org = tenantAuthorizationService.resolveAuthorizedOrganizationId(input.organizationId());
        tenantAuthorizationService.assertAuthorized(org, Permission.TOKEN_MANAGE);
        var user = SecurityContext.get();
        String actorId = user != null ? user.userId() : "SYSTEM";
        boolean revoked = requireAuthorizationClient().revokeToken(input.tokenId(), org, actorId);
        auditService.recordEvent(
                "AUTHORIZATION_TOKEN_REVOKED",
                actorId,
                "USER",
                org,
                "AUTHORIZATION_TOKEN",
                input.tokenId(),
                "REVOKE",
                revoked ? "SUCCESS" : "FAILED",
                null,
                null
        );
        return revoked;
    }

    private AuthorizationClient requireAuthorizationClient() {
        if (authorizationClient == null) {
            throw new IllegalStateException("AuthorizationClient unavailable");
        }
        return authorizationClient;
    }

    // --- Capability-gated remote operations (OPS-01) ---

    @MutationMapping
    public StationCommandView requestStartTransaction(@Argument @Valid RequestStartTransactionInput input) {
        var station = requireStationForCommand(input.stationId(), input.organizationId());
        tenantAuthorizationService.assertAuthorized(station.organizationId(), Permission.STATION_COMMAND);

        var command = remoteStationCommandService.requestStartTransaction(
                station.id(),
                input.evseId(),
                input.idToken(),
                input.remoteStartId(),
                input.idempotencyKey()
        );

        var user = SecurityContext.get();
        auditService.recordEvent(
                "STATION_COMMAND_START_REQUESTED",
                user != null ? user.userId() : "SYSTEM",
                "USER",
                station.organizationId(),
                "STATION_COMMAND",
                command.id().toString(),
                "REQUEST_START",
                "SUCCESS",
                null,
                AdministrativeAuditService.metadata(Map.of(
                        "stationId", station.id(),
                        "evseId", String.valueOf(input.evseId()),
                        "action", command.action(),
                        "status", command.status().name()
                ))
        );
        return StationCommandView.from(command);
    }

    @MutationMapping
    public StationCommandView requestStopTransaction(@Argument @Valid RequestStopTransactionInput input) {
        var station = requireStationForCommand(input.stationId(), input.organizationId());
        tenantAuthorizationService.assertAuthorized(station.organizationId(), Permission.STATION_COMMAND);

        var command = remoteStationCommandService.requestStopTransaction(
                station.id(),
                input.transactionId(),
                input.idempotencyKey()
        );

        var user = SecurityContext.get();
        auditService.recordEvent(
                "STATION_COMMAND_STOP_REQUESTED",
                user != null ? user.userId() : "SYSTEM",
                "USER",
                station.organizationId(),
                "STATION_COMMAND",
                command.id().toString(),
                "REQUEST_STOP",
                "SUCCESS",
                null,
                AdministrativeAuditService.metadata(Map.of(
                        "stationId", station.id(),
                        "transactionId", input.transactionId(),
                        "action", command.action(),
                        "status", command.status().name()
                ))
        );
        return StationCommandView.from(command);
    }

    // --- DRV-04 driver remote command product surface (fail-closed) ---

    @MutationMapping
    public DriverCommandDecisionView driverRequestStartTransaction(
            @Argument @Valid DriverRequestStartInput input
    ) {
        var station = requireStationForCommand(input.stationId(), input.organizationId());
        tenantAuthorizationService.assertAuthorized(station.organizationId(), Permission.DRIVER_COMMAND);
        String driverSubjectId = requireAuthenticatedDriverSubject();

        var decision = driverRemoteCommandService.requestStart(
                station.id(),
                input.evseId(),
                driverSubjectId,
                input.idempotencyKey()
        );

        auditService.recordEvent(
                "DRIVER_COMMAND_START_EVALUATED",
                driverSubjectId,
                "USER",
                station.organizationId(),
                "DRIVER_COMMAND",
                station.id(),
                "DRIVER_REQUEST_START",
                decision.dispatched() ? "SUCCESS" : "DENIED",
                null,
                AdministrativeAuditService.metadata(Map.of(
                        "stationId", station.id(),
                        "evseId", String.valueOf(input.evseId()),
                        "disposition", decision.disposition().name(),
                        "dispatchMode", decision.dispatchMode().name(),
                        "dispatched", String.valueOf(decision.dispatched())
                ))
        );
        return DriverCommandDecisionView.from(decision);
    }

    @MutationMapping
    public DriverCommandDecisionView driverRequestStopTransaction(
            @Argument @Valid DriverRequestStopInput input
    ) {
        var station = requireStationForCommand(input.stationId(), input.organizationId());
        tenantAuthorizationService.assertAuthorized(station.organizationId(), Permission.DRIVER_COMMAND);
        String driverSubjectId = requireAuthenticatedDriverSubject();

        var decision = driverRemoteCommandService.requestStop(
                station.organizationId(),
                station.id(),
                input.ownedSessionTransactionId(),
                driverSubjectId,
                input.idempotencyKey()
        );

        auditService.recordEvent(
                "DRIVER_COMMAND_STOP_EVALUATED",
                driverSubjectId,
                "USER",
                station.organizationId(),
                "DRIVER_COMMAND",
                station.id(),
                "DRIVER_REQUEST_STOP",
                decision.dispatched() ? "SUCCESS" : "DENIED",
                null,
                AdministrativeAuditService.metadata(Map.of(
                        "stationId", station.id(),
                        "ownedSessionTransactionId", input.ownedSessionTransactionId(),
                        "disposition", decision.disposition().name(),
                        "dispatchMode", decision.dispatchMode().name(),
                        "dispatched", String.valueOf(decision.dispatched())
                ))
        );
        return DriverCommandDecisionView.from(decision);
    }

    private String requireAuthenticatedDriverSubject() {
        var user = SecurityContext.get();
        if (user == null || user.userId() == null || user.userId().isBlank()) {
            throw new TenantAccessDeniedException(
                    "Authenticated driver subject required",
                    "DRIVER_COMMAND_DENIED",
                    null,
                    "DRIVER_COMMAND",
                    null,
                    "COMMAND"
            );
        }
        return user.userId();
    }

    private ChargingStation requireStationForCommand(String stationId, String organizationId) {
        String org = tenantAuthorizationService.resolveAuthorizedOrganizationId(organizationId);
        return stationQueryService.findByIdAndOrganizationId(stationId, org)
                .or(() -> stationQueryService.findById(stationId)
                        .filter(station -> org.equals(station.organizationId())))
                .orElseThrow(() -> new TenantAccessDeniedException(
                        "Station not found or not in organization",
                        "STATION_COMMAND_DENIED",
                        org,
                        "STATION",
                        stationId,
                        "COMMAND"
                ));
    }

    // --- Administrative Audit Query ---

    @QueryMapping
    public AuditEventPageView administrativeAuditEvents(
            @Argument String organizationId,
            @Argument Integer page,
            @Argument Integer size
    ) {
        String org = tenantAuthorizationService.resolveAuthorizedOrganizationId(organizationId);
        tenantAuthorizationService.assertAuthorized(org, Permission.AUDIT_READ);

        int p = page != null ? PageBounds.requirePage(page) : 0;
        int s = size != null ? PageBounds.requirePageSize(size) : PageBounds.DEFAULT_PAGE_SIZE;
        var paged = auditService.findEvents(org, p, s);

        return new AuditEventPageView(
                paged.getContent(),
                paged.getTotalElements(),
                paged.getTotalPages(),
                paged.getNumber(),
                paged.getSize()
        );
    }
}
