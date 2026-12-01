package com.voltgrid.station.persistence;

import com.voltgrid.station.infrastructure.persistence.jpa.OrganizationMembershipEntity;
import com.voltgrid.station.infrastructure.persistence.jpa.OrganizationMembershipJpaRepository;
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

@SpringBootTest(
        properties = {
                "voltgrid.kafka.outbox.relay-enabled=false",
                "spring.kafka.listener.auto-startup=false"
        }
)
@Import(PostgresTestConfiguration.class)
class OrganizationMembershipOptimisticLockIntegrationTests {

    @Autowired
    private OrganizationMembershipJpaRepository repository;

    @Autowired
    private TransactionTemplate transactionTemplate;

    @BeforeEach
    void seed() {
        repository.findAll().stream()
                .filter(m -> "mem-lock-001".equals(m.getId()))
                .forEach(repository::delete);
        repository.flush();
        repository.save(new OrganizationMembershipEntity(
                "mem-lock-001",
                "org_voltgrid_default",
                "user-lock-001",
                "user-lock-001@example.com",
                "ORG_OPERATOR",
                "ACTIVE"
        ));
    }

    @Test
    void concurrentStaleMembershipWriteIsRejected() {
        OrganizationMembershipEntity first = repository.findById("mem-lock-001").orElseThrow();
        OrganizationMembershipEntity second = repository.findById("mem-lock-001").orElseThrow();

        assertThat(first.getRowVersion()).isEqualTo(second.getRowVersion());

        transactionTemplate.executeWithoutResult(status -> {
            OrganizationMembershipEntity loaded = repository.findById("mem-lock-001").orElseThrow();
            loaded.setRole("ORG_ADMIN");
            repository.saveAndFlush(loaded);
        });

        second.setStatus("REVOKED");

        assertThatThrownBy(() -> transactionTemplate.executeWithoutResult(status ->
                repository.saveAndFlush(second)
        )).isInstanceOf(ObjectOptimisticLockingFailureException.class);

        OrganizationMembershipEntity reloaded = repository.findById("mem-lock-001").orElseThrow();
        assertThat(reloaded.getRole()).isEqualTo("ORG_ADMIN");
        assertThat(reloaded.getStatus()).isEqualTo("ACTIVE");
        assertThat(reloaded.getRowVersion()).isGreaterThan(0L);
    }
}
