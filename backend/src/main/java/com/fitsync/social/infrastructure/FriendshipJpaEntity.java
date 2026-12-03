package com.fitsync.social.infrastructure;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

/** A row of {@code social.friendship}. */
@Entity
@Table(name = "friendship", schema = "social")
class FriendshipJpaEntity {

    @Id
    private UUID id;

    @Column(name = "requester_id", nullable = false)
    private UUID requesterId;

    @Column(name = "addressee_id", nullable = false)
    private UUID addresseeId;

    @Column(nullable = false, length = 10)
    private String status;

    @Column(name = "requested_at", nullable = false)
    private Instant requestedAt;

    @Column(name = "responded_at")
    private Instant respondedAt;

    /** Required by JPA. */
    protected FriendshipJpaEntity() {
    }

    FriendshipJpaEntity(UUID id, UUID requesterId, UUID addresseeId, String status, Instant requestedAt,
                        Instant respondedAt) {
        this.id = id;
        this.requesterId = requesterId;
        this.addresseeId = addresseeId;
        this.status = status;
        this.requestedAt = requestedAt;
        this.respondedAt = respondedAt;
    }

    UUID getId() {
        return id;
    }

    UUID getRequesterId() {
        return requesterId;
    }

    UUID getAddresseeId() {
        return addresseeId;
    }

    String getStatus() {
        return status;
    }

    Instant getRequestedAt() {
        return requestedAt;
    }

    Instant getRespondedAt() {
        return respondedAt;
    }
}
