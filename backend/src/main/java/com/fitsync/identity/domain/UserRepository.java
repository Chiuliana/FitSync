package com.fitsync.identity.domain;

import java.util.Optional;

/** Port: where users are kept. Implemented by a JPA adapter in {@code infrastructure}, by a fake in tests. */
public interface UserRepository {

    Optional<User> findByEmail(Email email);

    boolean existsByEmail(Email email);

    void save(User user);
}
