package com.voltgrid.station.api.security;

import com.voltgrid.station.application.security.AdministrativeAuditService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Ingest for peer-service denied-action audits (Operations GraphQL tenant denials).
 * Membership denials via {@link OrganizationAccessController} already record locally;
 * this endpoint covers Ops-local denials that never call organization-access.
 */
@RestController
@RequestMapping("/api/operator/denied-audit")
public class DeniedAuditController {

    private final AdministrativeAuditService audit;

    public DeniedAuditController(AdministrativeAuditService audit) {
        this.audit = audit;
    }

    @PostMapping
    public ResponseEntity<Void> record(@Valid @RequestBody DeniedAuditRequest request) {
        var actor = SecurityContext.get();
        if (actor == null) {
            return ResponseEntity.status(401).build();
        }
        audit.recordDeniedEvent(
                request.eventType(),
                actor.userId(),
                "USER",
                request.organizationId(),
                request.resourceType(),
                request.resourceId() != null ? request.resourceId() : request.organizationId(),
                request.action(),
                request.reason(),
                request.correlationId()
        );
        return ResponseEntity.accepted().build();
    }

    public record DeniedAuditRequest(
            @NotBlank String eventType,
            @NotBlank String organizationId,
            @NotBlank String resourceType,
            String resourceId,
            @NotBlank String action,
            @NotBlank String reason,
            String correlationId
    ) {}
}
