package com.voltgrid.authorization.application.pnc;

import com.voltgrid.authorization.PostgresTestConfiguration;
import com.voltgrid.authorization.domain.pnc.PlugAndChargeActivationMode;
import com.voltgrid.authorization.domain.pnc.PlugAndChargeCertificateKind;
import com.voltgrid.authorization.domain.pnc.PlugAndChargeCertificateStatus;
import com.voltgrid.authorization.infrastructure.persistence.JpaPlugAndChargeStore;
import com.voltgrid.authorization.infrastructure.persistence.PlugAndChargeCertificateJpaRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest(
        properties = {
                "spring.grpc.server.port=0",
                "spring.kafka.listener.auto-startup=false",
                "management.otlp.metrics.export.enabled=false"
        }
)
@Import(PostgresTestConfiguration.class)
class JpaPlugAndChargeStoreIntegrationTests {

    private static final Instant NOW = Instant.parse("2026-12-01T20:15:00Z");
    private static final String ORG = "org_voltgrid_default";

    @Autowired
    private JpaPlugAndChargeStore store;

    @Autowired
    private PlugAndChargeCertificateJpaRepository repository;

    @BeforeEach
    void clean() {
        repository.deleteAll();
    }

    @Test
    void productionBeanIsJpaNotInMemory() {
        assertThat(store).isInstanceOf(JpaPlugAndChargeStore.class);
        assertThat(store).isNotInstanceOf(InMemoryPlugAndChargeStore.class);
    }

    @Test
    void registerAndRotateSurviveReloadWithActivationDisabled() {
        PlugAndChargeReadinessService service =
                new PlugAndChargeReadinessService(store, Clock.fixed(NOW, ZoneOffset.UTC));
        assertThat(service.activationMode()).isEqualTo(PlugAndChargeActivationMode.DISABLED);

        String issuer = service.sandboxIssuerFingerprint("voltgrid-sandbox-v2g-root");
        var registered = service.registerSandboxCertificate(
                ORG,
                PlugAndChargeCertificateKind.CONTRACT,
                "contract-subject-1",
                "sandbox-cert-material-1",
                issuer,
                NOW.minusSeconds(3600),
                NOW.plusSeconds(86400),
                true,
                false,
                "contract-subject-1"
        );
        assertThat(registered.status()).isEqualTo(PlugAndChargeCertificateStatus.VERIFIED_SANDBOX);
        assertThat(registered.productionActivated()).isFalse();

        var rotated = service.rotateSandboxCertificate(
                registered.id(),
                "sandbox-cert-material-2",
                NOW.minusSeconds(60),
                NOW.plusSeconds(86400)
        );
        assertThat(store.findById(registered.id()).orElseThrow().status())
                .isEqualTo(PlugAndChargeCertificateStatus.ROTATED);
        assertThat(store.findByFingerprint(rotated.fingerprintSha256())).isPresent();
        assertThat(store.listByOrganization(ORG)).hasSize(2);

        assertThatThrownBy(() -> service.activateProduction(rotated.id()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("DISABLED");
        assertThat(service.mayIssueProductionCertificates()).isFalse();
    }
}
