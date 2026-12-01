package com.voltgrid.station.api.graphql;

import com.voltgrid.station.api.security.SecurityContext;
import com.voltgrid.station.application.compliance.CommercialActivationGate;
import com.voltgrid.station.application.compliance.LegalSourceRegistry;
import com.voltgrid.station.application.security.TenantAccessDeniedException;
import com.voltgrid.station.application.security.TenantAuthorizationService;
import com.voltgrid.station.domain.security.AuthenticatedUser;
import com.voltgrid.station.domain.security.Permission;
import com.voltgrid.station.infrastructure.persistence.jpa.ComplianceAuthorityRecordJpaRepository;
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.stereotype.Controller;

import java.util.List;

/**
 * ADM-01 compliance registry GraphQL surface.
 * Read-only inventory + gate evaluation; counsel sources stay UNVERIFIED by default;
 * CommercialActivationGate is exposed (not claimed as live commercial go-live).
 */
@Controller
public class ComplianceRegistryGraphQlController {

    private final CommercialActivationGate commercialActivationGate;
    private final ComplianceAuthorityRecordJpaRepository complianceAuthorityRecords;
    private final LegalSourceRegistry legalSourceRegistry;
    private final TenantAuthorizationService tenantAuthorizationService;

    public ComplianceRegistryGraphQlController(
            CommercialActivationGate commercialActivationGate,
            ComplianceAuthorityRecordJpaRepository complianceAuthorityRecords,
            LegalSourceRegistry legalSourceRegistry,
            TenantAuthorizationService tenantAuthorizationService
    ) {
        this.commercialActivationGate = commercialActivationGate;
        this.complianceAuthorityRecords = complianceAuthorityRecords;
        this.legalSourceRegistry = legalSourceRegistry;
        this.tenantAuthorizationService = tenantAuthorizationService;
    }

    @QueryMapping
    public ComplianceRegistryStatusView complianceRegistryStatus(@Argument String organizationId) {
        String org = tenantAuthorizationService.resolveAuthorizedOrganizationId(organizationId);
        tenantAuthorizationService.assertAuthorized(org, Permission.ORG_READ);
        requireCurrentUserId(org);
        return ComplianceRegistryStatusView.current();
    }

    @QueryMapping
    public List<ComplianceAuthorityRecordView> complianceAuthorityRecords(@Argument String organizationId) {
        String org = tenantAuthorizationService.resolveAuthorizedOrganizationId(organizationId);
        tenantAuthorizationService.assertAuthorized(org, Permission.ORG_READ);
        requireCurrentUserId(org);
        return complianceAuthorityRecords.findByOrganizationIdOrderByTypeAndVersionDesc(org).stream()
                .map(record -> ComplianceAuthorityRecordView.from(record, legalSourceRegistry))
                .toList();
    }

    @QueryMapping
    public ComplianceAuthorityRecordView complianceAuthorityRecord(
            @Argument String organizationId,
            @Argument String recordId
    ) {
        String org = tenantAuthorizationService.resolveAuthorizedOrganizationId(organizationId);
        tenantAuthorizationService.assertAuthorized(org, Permission.ORG_READ);
        requireCurrentUserId(org);
        return complianceAuthorityRecords.findById(recordId)
                .filter(record -> org.equals(record.getOrganizationId()))
                .map(record -> ComplianceAuthorityRecordView.from(record, legalSourceRegistry))
                .orElse(null);
    }

    @QueryMapping
    public CommercialActivationEvaluationView evaluateCommercialActivation(@Argument String organizationId) {
        String org = tenantAuthorizationService.resolveAuthorizedOrganizationId(organizationId);
        tenantAuthorizationService.assertAuthorized(org, Permission.ORG_READ);
        requireCurrentUserId(org);
        return CommercialActivationEvaluationView.from(commercialActivationGate.evaluateOrganization(org));
    }

    private static String requireCurrentUserId(String organizationId) {
        AuthenticatedUser user = SecurityContext.get();
        if (user == null || user.userId() == null || user.userId().isBlank()) {
            throw TenantAccessDeniedException.of(
                    "Authenticated operator required",
                    "ACCESS_DENIED",
                    organizationId,
                    "ORGANIZATION",
                    organizationId,
                    Permission.ORG_READ.name()
            );
        }
        return user.userId();
    }
}
