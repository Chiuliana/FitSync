package com.fitsync.training.infrastructure;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/** One row of {@code training.personal_record} (FR-08). Its key has three columns, described by {@link Key}. */
@Entity
@Table(name = "personal_record", schema = "training")
@IdClass(PersonalRecordJpaEntity.Key.class)
class PersonalRecordJpaEntity {

    @Id
    @Column(name = "client_id")
    private UUID clientId;

    @Id
    @Column(name = "exercise_id")
    private UUID exerciseId;

    @Id
    @Column(length = 20)
    private String kind;

    @Column(name = "value_kg", nullable = false, precision = 6, scale = 2)
    private BigDecimal valueKg;

    @Column(name = "session_id", nullable = false)
    private UUID sessionId;

    @Column(name = "achieved_at", nullable = false)
    private Instant achievedAt;

    /** Required by JPA. */
    protected PersonalRecordJpaEntity() {
    }

    PersonalRecordJpaEntity(UUID clientId, UUID exerciseId, String kind, BigDecimal valueKg, UUID sessionId,
                            Instant achievedAt) {
        this.clientId = clientId;
        this.exerciseId = exerciseId;
        this.kind = kind;
        this.valueKg = valueKg;
        this.sessionId = sessionId;
        this.achievedAt = achievedAt;
    }

    UUID getClientId() {
        return clientId;
    }

    UUID getExerciseId() {
        return exerciseId;
    }

    String getKind() {
        return kind;
    }

    BigDecimal getValueKg() {
        return valueKg;
    }

    UUID getSessionId() {
        return sessionId;
    }

    Instant getAchievedAt() {
        return achievedAt;
    }

    /** The three key columns; JPA requires a key class with {@code equals} and {@code hashCode}. */
    static class Key implements Serializable {

        private UUID clientId;
        private UUID exerciseId;
        private String kind;

        /** Required by JPA. */
        protected Key() {
        }

        Key(UUID clientId, UUID exerciseId, String kind) {
            this.clientId = clientId;
            this.exerciseId = exerciseId;
            this.kind = kind;
        }

        @Override
        public boolean equals(Object other) {
            return other instanceof Key key && Objects.equals(clientId, key.clientId)
                    && Objects.equals(exerciseId, key.exerciseId) && Objects.equals(kind, key.kind);
        }

        @Override
        public int hashCode() {
            return Objects.hash(clientId, exerciseId, kind);
        }
    }
}
