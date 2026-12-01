package com.voltgrid.station.application.host;

public class HostSiteAccessDeniedException extends RuntimeException {

    private final String organizationId;
    private final String siteId;
    private final String userId;

    public HostSiteAccessDeniedException(String message, String organizationId, String siteId, String userId) {
        super(message);
        this.organizationId = organizationId;
        this.siteId = siteId;
        this.userId = userId;
    }

    public String organizationId() {
        return organizationId;
    }

    public String siteId() {
        return siteId;
    }

    public String userId() {
        return userId;
    }
}
