package com.voltgrid.station.persistence;

import com.voltgrid.station.infrastructure.persistence.jpa.SiteEntity;
import com.voltgrid.station.infrastructure.persistence.jpa.SiteJpaRepository;
import com.voltgrid.station.support.PostgresTestConfiguration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.transaction.support.TransactionTemplate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Concurrent geospatial/status-style saves on the same site row must fail closed
 * via JPA {@code @Version} rather than last-write-wins.
 */
@SpringBootTest(
        properties = {
                "voltgrid.kafka.outbox.relay-enabled=false",
                "spring.kafka.listener.auto-startup=false"
        }
)
@Import(PostgresTestConfiguration.class)
class SiteOptimisticLockIntegrationTests {

    private static final String SITE_ID = "site-lock-001";

    @Autowired
    private SiteJpaRepository siteRepository;

    @Autowired
    private TransactionTemplate transactionTemplate;

    @BeforeEach
    void seed() {
        siteRepository.findById(SITE_ID).ifPresent(siteRepository::delete);
        siteRepository.flush();
        siteRepository.saveAndFlush(new SiteEntity(
                SITE_ID,
                "org_voltgrid_default",
                "Lock Site",
                "ACTIVE"
        ));
    }

    @Test
    void concurrentStaleSiteWriteIsRejected() {
        SiteEntity first = siteRepository.findById(SITE_ID).orElseThrow();
        SiteEntity second = siteRepository.findById(SITE_ID).orElseThrow();
        assertThat(first.getRowVersion()).isEqualTo(second.getRowVersion());

        transactionTemplate.executeWithoutResult(status -> {
            SiteEntity loaded = siteRepository.findById(SITE_ID).orElseThrow();
            loaded.setName("Lock Site Updated");
            siteRepository.saveAndFlush(loaded);
        });

        second.setStatus("INACTIVE");

        assertThatThrownBy(() -> transactionTemplate.executeWithoutResult(status ->
                siteRepository.saveAndFlush(second)
        )).isInstanceOf(ObjectOptimisticLockingFailureException.class);

        SiteEntity reloaded = siteRepository.findById(SITE_ID).orElseThrow();
        assertThat(reloaded.getName()).isEqualTo("Lock Site Updated");
        assertThat(reloaded.getStatus()).isEqualTo("ACTIVE");
        assertThat(reloaded.getRowVersion()).isGreaterThan(0L);
    }
}
