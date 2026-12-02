package com.fitsync.identity.infrastructure;

import com.fitsync.identity.domain.Profile;
import com.fitsync.identity.domain.ProfileRepository;
import com.fitsync.identity.domain.UserId;
import java.util.Optional;
import org.springframework.stereotype.Component;

/**
 * Adapter: implements the domain's {@link ProfileRepository} port with JPA. Because the id already exists,
 * {@code save} updates the row when there is one and inserts it otherwise, which is the "replace" the port promises.
 */
@Component
class JpaProfileRepository implements ProfileRepository {

    private final ProfileJpaRepository jpa;

    JpaProfileRepository(ProfileJpaRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    public Optional<Profile> findByUserId(UserId userId) {
        return jpa.findById(userId.value()).map(ProfileMapper::toDomain);
    }

    @Override
    public void save(Profile profile) {
        jpa.save(ProfileMapper.toEntity(profile));
    }
}
