package com.fitsync.sharedkernel;

import java.util.Objects;

/**
 * Base class for domain entities: objects with an identity that lasts over time.
 * <p>
 * Two entities are equal when they are of the same class and have the same id,
 * even if their other fields differ (a workout session stays the same session after a set is added).
 * The id is created by the domain (e.g. a {@code WorkoutSessionId} record wrapping a UUID), not by the database,
 * so an entity is complete and comparable from the moment it is created.
 *
 * @param <ID> the type of the identifier, usually a small record such as {@code WorkoutSessionId}
 */
public abstract class Entity<ID> {

    private final ID id;

    protected Entity(ID id) {
        this.id = Objects.requireNonNull(id, "id must not be null");
    }

    public ID id() {
        return id;
    }

    @Override
    public final boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (other == null || getClass() != other.getClass()) {
            return false;
        }
        return id.equals(((Entity<?>) other).id);
    }

    @Override
    public final int hashCode() {
        return id.hashCode();
    }
}
