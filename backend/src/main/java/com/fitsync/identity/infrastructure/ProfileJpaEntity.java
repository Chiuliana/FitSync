package com.fitsync.identity.infrastructure;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDate;
import java.util.UUID;

/** The database shape of a profile: one row of {@code identity.profile}. {@link ProfileMapper} converts it. */
@Entity
@Table(name = "profile", schema = "identity")
class ProfileJpaEntity {

    @Id
    @Column(name = "user_id")
    private UUID userId;

    @Column(name = "birth_date", nullable = false)
    private LocalDate birthDate;

    @Column(nullable = false, length = 6)
    private String sex;

    @Column(name = "height_cm", nullable = false)
    private short heightCm;

    @Column(name = "activity_level", nullable = false, length = 11)
    private String activityLevel;

    @Column(nullable = false, length = 8)
    private String goal;

    /** Required by JPA. */
    protected ProfileJpaEntity() {
    }

    ProfileJpaEntity(UUID userId, LocalDate birthDate, String sex, short heightCm, String activityLevel, String goal) {
        this.userId = userId;
        this.birthDate = birthDate;
        this.sex = sex;
        this.heightCm = heightCm;
        this.activityLevel = activityLevel;
        this.goal = goal;
    }

    UUID getUserId() {
        return userId;
    }

    LocalDate getBirthDate() {
        return birthDate;
    }

    String getSex() {
        return sex;
    }

    short getHeightCm() {
        return heightCm;
    }

    String getActivityLevel() {
        return activityLevel;
    }

    String getGoal() {
        return goal;
    }
}
