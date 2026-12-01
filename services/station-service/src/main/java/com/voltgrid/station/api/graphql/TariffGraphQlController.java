package com.voltgrid.station.api.graphql;

import com.voltgrid.station.application.security.TenantAuthorizationService;
import com.voltgrid.station.application.tariff.TariffQuoteService;
import com.voltgrid.station.application.tariff.TariffVersionLifecycleService;
import com.voltgrid.station.domain.security.Permission;
import com.voltgrid.station.domain.tariff.SessionUsage;
import jakarta.validation.Valid;
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.MutationMapping;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.stereotype.Controller;

import java.math.BigDecimal;
import java.util.List;

/**
 * PAY-01 tariff product surface. Quotes freeze immutable snapshots; payment capture stays disabled.
 */
@Controller
public class TariffGraphQlController {

    private final TariffVersionLifecycleService tariffLifecycleService;
    private final TariffQuoteService tariffQuoteService;
    private final TenantAuthorizationService tenantAuthorizationService;

    public TariffGraphQlController(
            TariffVersionLifecycleService tariffLifecycleService,
            TariffQuoteService tariffQuoteService,
            TenantAuthorizationService tenantAuthorizationService
    ) {
        this.tariffLifecycleService = tariffLifecycleService;
        this.tariffQuoteService = tariffQuoteService;
        this.tenantAuthorizationService = tenantAuthorizationService;
    }

    @QueryMapping
    public List<TariffVersionView> tariffVersions(@Argument String organizationId) {
        String org = tenantAuthorizationService.resolveAuthorizedOrganizationId(organizationId);
        tenantAuthorizationService.assertAuthorized(org, Permission.TARIFF_READ);
        return tariffLifecycleService.listOrganizationTariffs(org).stream()
                .map(TariffVersionView::from)
                .toList();
    }

    @MutationMapping
    public TariffQuoteView createTariffQuote(@Argument @Valid CreateTariffQuoteInput input) {
        String org = tenantAuthorizationService.resolveAuthorizedOrganizationId(input.organizationId());
        tenantAuthorizationService.assertAuthorized(org, Permission.TARIFF_READ);

        SessionUsage usage = SessionUsage.estimate(
                toBigDecimal(input.energyKwh()),
                toBigDecimal(input.durationMinutes()),
                toBigDecimal(input.idleMinutes())
        );
        var snapshot = tariffQuoteService.quote(
                org,
                blankToNull(input.siteId()),
                blankToNull(input.stationId()),
                input.evseId(),
                usage
        );
        return TariffQuoteView.from(snapshot);
    }

    private static BigDecimal toBigDecimal(Double value) {
        return value == null ? null : BigDecimal.valueOf(value);
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
