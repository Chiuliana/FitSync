package com.fitsync.social.infrastructure;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;
import java.io.Serializable;
import java.util.Objects;
import java.util.UUID;

/** One row of {@code social.privacy_setting}: one client, one kind of data, one level (FR-20). */
@Entity
@Table(name = "privacy_setting", schema = "social")
@IdClass(PrivacySettingJpaEntity.Key.class)
class PrivacySettingJpaEntity {

    @Id
    @Column(name = "user_id")
    private UUID userId;

    @Id
    @Column(name = "data_type", length = 10)
    private String dataType;

    @Column(nullable = false, length = 10)
    private String visibility;

    /** Required by JPA. */
    protected PrivacySettingJpaEntity() {
    }

    PrivacySettingJpaEntity(UUID userId, String dataType, String visibility) {
        this.userId = userId;
        this.dataType = dataType;
        this.visibility = visibility;
    }

    UUID getUserId() {
        return userId;
    }

    String getDataType() {
        return dataType;
    }

    String getVisibility() {
        return visibility;
    }

    /** The two key columns; JPA requires a key class with {@code equals} and {@code hashCode}. */
    static class Key implements Serializable {

        private UUID userId;
        private String dataType;

        /** Required by JPA. */
        protected Key() {
        }

        Key(UUID userId, String dataType) {
            this.userId = userId;
            this.dataType = dataType;
        }

        @Override
        public boolean equals(Object other) {
            return other instanceof Key key && Objects.equals(userId, key.userId)
                    && Objects.equals(dataType, key.dataType);
        }

        @Override
        public int hashCode() {
            return Objects.hash(userId, dataType);
        }
    }
}
