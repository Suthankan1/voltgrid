package com.voltgrid.station.infrastructure.persistence.jpa;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;

import java.io.Serializable;
import java.time.Instant;
import java.util.Objects;

@Entity
@Table(name = "partner_api_idempotency_keys")
@IdClass(PartnerApiIdempotencyKeyEntity.Pk.class)
public class PartnerApiIdempotencyKeyEntity {

    @Id
    @Column(name = "organization_id", nullable = false, length = 64)
    private String organizationId;

    @Id
    @Column(name = "idempotency_key", nullable = false, length = 128)
    private String idempotencyKey;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected PartnerApiIdempotencyKeyEntity() {
    }

    public PartnerApiIdempotencyKeyEntity(String organizationId, String idempotencyKey, Instant createdAt) {
        this.organizationId = Objects.requireNonNull(organizationId, "organizationId");
        this.idempotencyKey = Objects.requireNonNull(idempotencyKey, "idempotencyKey");
        this.createdAt = Objects.requireNonNull(createdAt, "createdAt");
    }

    public String getOrganizationId() {
        return organizationId;
    }

    public String getIdempotencyKey() {
        return idempotencyKey;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public static final class Pk implements Serializable {
        private String organizationId;
        private String idempotencyKey;

        public Pk() {
        }

        public Pk(String organizationId, String idempotencyKey) {
            this.organizationId = organizationId;
            this.idempotencyKey = idempotencyKey;
        }

        @Override
        public boolean equals(Object o) {
            if (this == o) {
                return true;
            }
            if (!(o instanceof Pk pk)) {
                return false;
            }
            return Objects.equals(organizationId, pk.organizationId)
                    && Objects.equals(idempotencyKey, pk.idempotencyKey);
        }

        @Override
        public int hashCode() {
            return Objects.hash(organizationId, idempotencyKey);
        }
    }
}
