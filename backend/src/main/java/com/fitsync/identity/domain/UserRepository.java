package com.fitsync.identity.domain;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

/** Port: where users are kept. Implemented by a JPA adapter in {@code infrastructure}, by a fake in tests. */
public interface UserRepository {

    Optional<User> findByEmail(Email email);

    /** The users with these ids; unknown ids are left out. */
    List<User> findAllById(Collection<UserId> ids);

    boolean existsByEmail(Email email);

    void save(User user);

    /** Every account, the newest first (FR-29: the administrator's list). */
    List<User> findAll();
}
