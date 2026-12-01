package com.fitsync.identity.domain;

/** Port: turns a password into a one-way hash and checks a password against a hash (BCrypt in production). */
public interface PasswordHasher {

    PasswordHash hash(Password password);

    boolean matches(Password password, PasswordHash hash);
}
