package com.voltgrid.station.infrastructure.persistence.jpa;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "session_receipt_sequences")
public class SessionReceiptSequenceEntity {

    @Id
    @Column(name = "organization_id", nullable = false, updatable = false)
    private String organizationId;

    @Column(name = "next_sequence", nullable = false)
    private long nextSequence = 1L;

    protected SessionReceiptSequenceEntity() {}

    public SessionReceiptSequenceEntity(String organizationId, long nextSequence) {
        this.organizationId = organizationId;
        this.nextSequence = nextSequence;
    }

    public String getOrganizationId() { return organizationId; }
    public long getNextSequence() { return nextSequence; }

    public long allocateNext() {
        long allocated = nextSequence;
        nextSequence = nextSequence + 1;
        return allocated;
    }
}
