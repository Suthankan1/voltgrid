package com.voltgrid.station.api.graphql;

import com.voltgrid.station.api.security.SecurityContext;
import com.voltgrid.station.application.fleet.FleetAccessDeniedException;
import com.voltgrid.station.application.security.TenantAccessDeniedException;
import com.voltgrid.station.application.security.TenantAuthorizationService;
import com.voltgrid.station.application.wallet.WalletService;
import com.voltgrid.station.application.wallet.WalletStore;
import com.voltgrid.station.domain.security.AuthenticatedUser;
import com.voltgrid.station.domain.security.Permission;
import com.voltgrid.station.domain.wallet.WalletAccount;
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.MutationMapping;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.stereotype.Controller;

import java.math.BigDecimal;

/**
 * PAY-04 wallet GraphQL surface.
 * Live money movement stays DISABLED; sandbox ledger only.
 */
@Controller
public class WalletGraphQlController {

    private final WalletService walletService;
    private final WalletStore walletStore;
    private final TenantAuthorizationService tenantAuthorizationService;

    public WalletGraphQlController(
            WalletService walletService,
            WalletStore walletStore,
            TenantAuthorizationService tenantAuthorizationService
    ) {
        this.walletService = walletService;
        this.walletStore = walletStore;
        this.tenantAuthorizationService = tenantAuthorizationService;
    }

    @QueryMapping
    public WalletStatusView walletStatus(@Argument String organizationId) {
        String org = tenantAuthorizationService.resolveAuthorizedOrganizationId(organizationId);
        tenantAuthorizationService.assertAuthorized(org, Permission.ORG_READ);
        requireCurrentUserId(org);
        return WalletStatusView.current();
    }

    @QueryMapping
    public WalletAccountView walletAccount(
            @Argument String organizationId,
            @Argument String accountId
    ) {
        String org = tenantAuthorizationService.resolveAuthorizedOrganizationId(organizationId);
        tenantAuthorizationService.assertAuthorized(org, Permission.ORG_READ);
        requireCurrentUserId(org);
        return walletStore.findById(accountId)
                .filter(account -> account.organizationId().equals(org))
                .map(WalletAccountView::from)
                .orElse(null);
    }

    @QueryMapping
    public WalletAccountView walletAccountByOwner(
            @Argument String organizationId,
            @Argument String ownerSubjectId
    ) {
        String org = tenantAuthorizationService.resolveAuthorizedOrganizationId(organizationId);
        tenantAuthorizationService.assertAuthorized(org, Permission.ORG_READ);
        requireCurrentUserId(org);
        return walletStore.findByOwner(org, ownerSubjectId)
                .map(WalletAccountView::from)
                .orElse(null);
    }

    @MutationMapping
    public WalletAccountView openSandboxWallet(@Argument OpenSandboxWalletInput input) {
        String org = tenantAuthorizationService.resolveAuthorizedOrganizationId(input.organizationId());
        tenantAuthorizationService.assertAuthorized(org, Permission.ORG_MANAGE);
        requireCurrentUserId(org);
        return WalletAccountView.from(walletService.openSandboxAccount(org, input.ownerSubjectId()));
    }

    @MutationMapping
    public WalletAccountView creditSandboxWallet(@Argument CreditSandboxWalletInput input) {
        String org = tenantAuthorizationService.resolveAuthorizedOrganizationId(input.organizationId());
        tenantAuthorizationService.assertAuthorized(org, Permission.ORG_MANAGE);
        requireCurrentUserId(org);
        requireOwnedAccount(org, input.accountId());
        return WalletAccountView.from(walletService.creditSandbox(
                input.accountId(),
                parseAmount(input.amountLkr()),
                input.idempotencyKey()
        ));
    }

    @MutationMapping
    public WalletAccountView holdSandboxWallet(@Argument HoldSandboxWalletInput input) {
        String org = tenantAuthorizationService.resolveAuthorizedOrganizationId(input.organizationId());
        tenantAuthorizationService.assertAuthorized(org, Permission.ORG_MANAGE);
        requireCurrentUserId(org);
        requireOwnedAccount(org, input.accountId());
        return WalletAccountView.from(walletService.holdForSession(
                input.accountId(),
                parseAmount(input.amountLkr())
        ));
    }

    private WalletAccount requireOwnedAccount(String organizationId, String accountId) {
        WalletAccount account = walletStore.findById(accountId)
                .orElseThrow(() -> new FleetAccessDeniedException("Wallet account not found"));
        if (!account.organizationId().equals(organizationId)) {
            throw new FleetAccessDeniedException("Wallet account not in active organization");
        }
        return account;
    }

    private static BigDecimal parseAmount(String raw) {
        if (raw == null || raw.isBlank()) {
            throw new IllegalArgumentException("amountLkr is required");
        }
        try {
            return new BigDecimal(raw.trim());
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException("amountLkr must be a decimal string");
        }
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
