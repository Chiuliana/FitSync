package com.fitsync.identity.infrastructure;

import com.fitsync.identity.domain.Email;
import java.util.List;
import java.util.Collection;
import com.fitsync.identity.domain.UserId;
import com.fitsync.identity.domain.User;
import com.fitsync.identity.domain.UserRepository;
import java.util.Optional;
import org.springframework.stereotype.Component;

/** Adapter: implements the domain's {@link UserRepository} port with JPA and PostgreSQL. */
@Component
class JpaUserRepository implements UserRepository {

    private final UserJpaRepository jpa;

    JpaUserRepository(UserJpaRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    public Optional<User> findByEmail(Email email) {
        return jpa.findByEmail(email.value()).map(UserMapper::toDomain);
    }

    @Override
    public List<User> findAllById(Collection<UserId> ids) {
        return jpa.findAllById(ids.stream().map(UserId::value).toList()).stream().map(UserMapper::toDomain).toList();
    }

    @Override
    public boolean existsByEmail(Email email) {
        return jpa.existsByEmail(email.value());
    }

    @Override
    public List<User> findAll() {
        return jpa.findAll(org.springframework.data.domain.Sort.by(
                org.springframework.data.domain.Sort.Direction.DESC, "registeredAt")).stream()
                .map(UserMapper::toDomain).toList();
    }

    @Override
    public void save(User user) {
        jpa.save(UserMapper.toEntity(user));
    }
}
