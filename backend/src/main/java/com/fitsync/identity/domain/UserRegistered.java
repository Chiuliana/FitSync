package com.fitsync.identity.domain;

import com.fitsync.sharedkernel.DomainEvent;
import java.time.Instant;

/**
 * A new account was created. Internal to Identity for now: when another module needs to react
 * (e.g. a welcome notification), an integration event will be published in {@code identity.contracts}.
 */
public record UserRegistered(UserId userId, Email email, Role role, Instant occurredOn) implements DomainEvent {
}
