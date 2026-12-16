package com.fitsync.sharedkernel;

/**
 * A {@link DomainEvent} that other modules may react to. Public events live in the publishing module's
 * {@code contracts} package and carry JDK types only (ADR 0004).
 * <p>
 * The difference is also in the delivery. An internal event reaches its observers at once, in the publisher's
 * transaction, so a module's own changes are saved together or not at all. A public event is delivered only after
 * that transaction has committed, and a module that fails to react never undoes what the publisher did.
 */
public interface PublicEvent extends DomainEvent {
}
