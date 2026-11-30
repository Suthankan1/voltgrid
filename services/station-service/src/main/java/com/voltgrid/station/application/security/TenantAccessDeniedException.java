package com.voltgrid.station.application.security;

public class TenantAccessDeniedException extends RuntimeException {

    private final String eventType;
    private final String organizationId;
    private final String resourceType;
    private final String resourceId;
    private final String action;

    public TenantAccessDeniedException(String message) {
        this(message, "ACCESS_DENIED", null, "ORGANIZATION", null, "AUTHORIZE");
    }

    public TenantAccessDeniedException(
            String message,
            String eventType,
            String organizationId,
            String resourceType,
            String resourceId,
            String action
    ) {
        super(message);
        this.eventType = eventType != null && !eventType.isBlank() ? eventType : "ACCESS_DENIED";
        this.organizationId = organizationId;
        this.resourceType = resourceType != null && !resourceType.isBlank() ? resourceType : "ORGANIZATION";
        this.resourceId = resourceId;
        this.action = action != null && !action.isBlank() ? action : "AUTHORIZE";
    }

    public static TenantAccessDeniedException of(
            String message,
            String eventType,
            String organizationId,
            String resourceType,
            String resourceId,
            String action
    ) {
        return new TenantAccessDeniedException(message, eventType, organizationId, resourceType, resourceId, action);
    }

    public String eventType() {
        return eventType;
    }

    public String organizationId() {
        return organizationId;
    }

    public String resourceType() {
        return resourceType;
    }

    public String resourceId() {
        return resourceId;
    }

    public String action() {
        return action;
    }
}
