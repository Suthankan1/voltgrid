package com.voltgrid.station.api.graphql;

import com.voltgrid.station.api.security.SecurityContext;
import com.voltgrid.station.application.security.TenantAuthorizationService;
import com.voltgrid.station.application.wallet.WalletService;
import com.voltgrid.station.application.wallet.WalletStore;
import com.voltgrid.station.domain.security.AuthenticatedUser;
import com.voltgrid.station.domain.security.Permission;
import com.voltgrid.station.domain.wallet.WalletAccount;
import com.voltgrid.station.domain.wallet.WalletAccountStatus;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.graphql.test.autoconfigure.GraphQlTest;
import org.springframework.context.annotation.Import;
import org.springframework.graphql.test.tester.GraphQlTester;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Optional;
import java.util.Set;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@GraphQlTest(WalletGraphQlController.class)
@Import(StationGraphQlExceptionHandler.class)
class WalletGraphQlControllerTests {

    @Autowired
    private GraphQlTester graphQlTester;

    @MockitoBean
    private WalletService walletService;

    @MockitoBean
    private WalletStore walletStore;

    @MockitoBean
    private TenantAuthorizationService tenantAuthorizationService;

    @BeforeEach
    void setUp() {
        when(tenantAuthorizationService.resolveAuthorizedOrganizationId(any())).thenReturn("org-a");
        SecurityContext.set(new AuthenticatedUser("ops-1", "ops@voltgrid.lk", Set.of("ORG_ADMIN"), "org-a"));
    }

    @AfterEach
    void tearDown() {
        SecurityContext.clear();
    }

    @Test
    void shouldReportLiveModeDisabled() {
        graphQlTester.document("""
                query {
                  walletStatus(organizationId: "org-a") {
                    liveMode
                    liveMoneyMovementAllowed
                    sandboxLedgerAllowed
                  }
                }
                """)
                .execute()
                .path("walletStatus.liveMode").entity(String.class).isEqualTo("DISABLED")
                .path("walletStatus.liveMoneyMovementAllowed").entity(Boolean.class).isEqualTo(false)
                .path("walletStatus.sandboxLedgerAllowed").entity(Boolean.class).isEqualTo(true);

        verify(tenantAuthorizationService).assertAuthorized("org-a", Permission.ORG_READ);
    }

    @Test
    void shouldOpenCreditAndHoldSandboxWithoutLiveMovement() {
        WalletAccount opened = sample("100.00", "0.00", 1);
        WalletAccount credited = sample("150.00", "0.00", 2);
        WalletAccount held = sample("100.00", "50.00", 3);

        when(walletService.openSandboxAccount("org-a", "drv-1")).thenReturn(opened);
        when(walletStore.findById("wal_1")).thenReturn(Optional.of(opened), Optional.of(credited));
        when(walletService.creditSandbox(eq("wal_1"), eq(new BigDecimal("50.00")), eq("idemp-1")))
                .thenReturn(credited);
        when(walletService.holdForSession(eq("wal_1"), eq(new BigDecimal("50.00")))).thenReturn(held);

        graphQlTester.document("""
                mutation {
                  openSandboxWallet(input: {
                    organizationId: "org-a"
                    ownerSubjectId: "drv-1"
                  }) {
                    id
                    availableBalanceLkr
                    liveMoneyMovementAuthorized
                    status
                  }
                }
                """)
                .execute()
                .path("openSandboxWallet.id").entity(String.class).isEqualTo("wal_1")
                .path("openSandboxWallet.liveMoneyMovementAuthorized").entity(Boolean.class).isEqualTo(false);

        graphQlTester.document("""
                mutation {
                  creditSandboxWallet(input: {
                    organizationId: "org-a"
                    accountId: "wal_1"
                    amountLkr: "50.00"
                    idempotencyKey: "idemp-1"
                  }) {
                    availableBalanceLkr
                    liveMoneyMovementAuthorized
                  }
                }
                """)
                .execute()
                .path("creditSandboxWallet.availableBalanceLkr").entity(String.class).isEqualTo("150.00")
                .path("creditSandboxWallet.liveMoneyMovementAuthorized").entity(Boolean.class).isEqualTo(false);

        graphQlTester.document("""
                mutation {
                  holdSandboxWallet(input: {
                    organizationId: "org-a"
                    accountId: "wal_1"
                    amountLkr: "50.00"
                  }) {
                    availableBalanceLkr
                    heldBalanceLkr
                    liveMoneyMovementAuthorized
                  }
                }
                """)
                .execute()
                .path("holdSandboxWallet.availableBalanceLkr").entity(String.class).isEqualTo("100.00")
                .path("holdSandboxWallet.heldBalanceLkr").entity(String.class).isEqualTo("50.00")
                .path("holdSandboxWallet.liveMoneyMovementAuthorized").entity(Boolean.class).isEqualTo(false);

        verify(tenantAuthorizationService, atLeastOnce()).assertAuthorized("org-a", Permission.ORG_MANAGE);
    }

    private static WalletAccount sample(String available, String held, int version) {
        return new WalletAccount(
                "wal_1", "org-a", "drv-1",
                new BigDecimal(available), new BigDecimal(held),
                WalletAccountStatus.ACTIVE_SANDBOX, false,
                "Sandbox wallet; live money movement DISABLED",
                version,
                Instant.parse("2026-12-01T10:00:00Z"),
                Instant.parse("2026-12-01T10:05:00Z")
        );
    }
}
