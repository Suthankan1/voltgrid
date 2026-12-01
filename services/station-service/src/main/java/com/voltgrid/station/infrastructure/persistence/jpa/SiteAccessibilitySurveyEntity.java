package com.voltgrid.station.infrastructure.persistence.jpa;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.Objects;

@Entity
@Table(name = "site_accessibility_surveys")
public class SiteAccessibilitySurveyEntity {

    @Id
    @Column(name = "id", nullable = false, length = 64)
    private String id;

    @Column(name = "organization_id", nullable = false, length = 64)
    private String organizationId;

    @Column(name = "site_id", nullable = false, length = 64)
    private String siteId;

    @Column(name = "survey_at", nullable = false)
    private Instant surveyAt;

    @Column(name = "source", nullable = false, length = 128)
    private String source;

    @Column(name = "surveyed_by", nullable = false, length = 255)
    private String surveyedBy;

    @Column(name = "wheelchair_access", nullable = false, length = 32)
    private String wheelchairAccess;

    @Column(name = "accessible_parking", nullable = false, length = 32)
    private String accessibleParking;

    @Column(name = "connector_reach", nullable = false, length = 32)
    private String connectorReach;

    @Column(name = "approach_path", nullable = false, length = 32)
    private String approachPath;

    @Column(name = "lighting", nullable = false, length = 32)
    private String lighting;

    @Column(name = "assistance_available", nullable = false, length = 32)
    private String assistanceAvailable;

    @Column(name = "notes")
    private String notes;

    @Column(name = "status", nullable = false, length = 32)
    private String status;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected SiteAccessibilitySurveyEntity() {
    }

    public SiteAccessibilitySurveyEntity(
            String id,
            String organizationId,
            String siteId,
            Instant surveyAt,
            String source,
            String surveyedBy,
            String wheelchairAccess,
            String accessibleParking,
            String connectorReach,
            String approachPath,
            String lighting,
            String assistanceAvailable,
            String notes,
            String status,
            Instant createdAt
    ) {
        this.id = Objects.requireNonNull(id, "id");
        this.organizationId = Objects.requireNonNull(organizationId, "organizationId");
        this.siteId = Objects.requireNonNull(siteId, "siteId");
        this.surveyAt = Objects.requireNonNull(surveyAt, "surveyAt");
        this.source = Objects.requireNonNull(source, "source");
        this.surveyedBy = Objects.requireNonNull(surveyedBy, "surveyedBy");
        this.wheelchairAccess = Objects.requireNonNull(wheelchairAccess, "wheelchairAccess");
        this.accessibleParking = Objects.requireNonNull(accessibleParking, "accessibleParking");
        this.connectorReach = Objects.requireNonNull(connectorReach, "connectorReach");
        this.approachPath = Objects.requireNonNull(approachPath, "approachPath");
        this.lighting = Objects.requireNonNull(lighting, "lighting");
        this.assistanceAvailable = Objects.requireNonNull(assistanceAvailable, "assistanceAvailable");
        this.notes = notes;
        this.status = Objects.requireNonNull(status, "status");
        this.createdAt = Objects.requireNonNull(createdAt, "createdAt");
    }

    public String getId() {
        return id;
    }

    public String getOrganizationId() {
        return organizationId;
    }

    public String getSiteId() {
        return siteId;
    }

    public Instant getSurveyAt() {
        return surveyAt;
    }

    public String getSource() {
        return source;
    }

    public String getSurveyedBy() {
        return surveyedBy;
    }

    public String getWheelchairAccess() {
        return wheelchairAccess;
    }

    public String getAccessibleParking() {
        return accessibleParking;
    }

    public String getConnectorReach() {
        return connectorReach;
    }

    public String getApproachPath() {
        return approachPath;
    }

    public String getLighting() {
        return lighting;
    }

    public String getAssistanceAvailable() {
        return assistanceAvailable;
    }

    public String getNotes() {
        return notes;
    }

    public String getStatus() {
        return status;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void replaceMutableState(String status) {
        this.status = Objects.requireNonNull(status, "status");
    }
}
