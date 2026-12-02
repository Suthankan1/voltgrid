package com.voltgrid.authorization.infrastructure.persistence;

import com.voltgrid.authorization.PostgresTestConfiguration;
import com.voltgrid.authorization.domain.AuthorizationTokenStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@Import(PostgresTestConfiguration.class)
class AuthorizationTokenOptimisticLockIntegrationTests {

    @Autowired
    private AuthorizationTokenRepository tokenRepository;

    @Autowired
    private TransactionTemplate transactionTemplate;

    private UUID tokenId;

    @BeforeEach
    void seed() {
        tokenRepository.deleteAll();
        tokenRepository.flush();
        Instant now = Instant.parse("2026-12-02T06:30:00Z");
        AuthorizationTokenEntity entity = new AuthorizationTokenEntity(
                UUID.randomUUID(),
                "a".repeat(64),
                AuthorizationTokenStatus.ACTIVE,
                null,
                "v1",
                "org-lock-001",
                null,
                null,
                "lock-token",
                "LOCK",
                null,
                now,
                now
        );
        tokenRepository.saveAndFlush(entity);
        tokenId = entity.getId();
    }

    @Test
    void concurrentStaleTokenWriteIsRejected() {
        AuthorizationTokenEntity first = tokenRepository.findById(tokenId).orElseThrow();
        AuthorizationTokenEntity second = tokenRepository.findById(tokenId).orElseThrow();
        assertThat(first.getRowVersion()).isEqualTo(second.getRowVersion());

        transactionTemplate.executeWithoutResult(status -> {
            AuthorizationTokenEntity loaded = tokenRepository.findById(tokenId).orElseThrow();
            loaded.setAssignedUserId("user-winner");
            loaded.setUpdatedAt(Instant.parse("2026-12-02T06:31:00Z"));
            tokenRepository.saveAndFlush(loaded);
        });

        second.setStatus(AuthorizationTokenStatus.BLOCKED);
        second.setRevokedAt(Instant.parse("2026-12-02T06:32:00Z"));
        second.setUpdatedAt(Instant.parse("2026-12-02T06:32:00Z"));

        assertThatThrownBy(() -> transactionTemplate.executeWithoutResult(status ->
                tokenRepository.saveAndFlush(second)
        )).isInstanceOf(ObjectOptimisticLockingFailureException.class);

        AuthorizationTokenEntity reloaded = tokenRepository.findById(tokenId).orElseThrow();
        assertThat(reloaded.getAssignedUserId()).isEqualTo("user-winner");
        assertThat(reloaded.getStatus()).isEqualTo(AuthorizationTokenStatus.ACTIVE);
        assertThat(reloaded.getRowVersion()).isGreaterThan(0L);
    }
}
