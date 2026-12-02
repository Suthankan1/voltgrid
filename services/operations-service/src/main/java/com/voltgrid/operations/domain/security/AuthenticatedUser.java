package com.voltgrid.operations.domain.security;

public record AuthenticatedUser(
        String userId,
        String email,
        OrganizationRole role,
        String activeOrganizationId
) {}
