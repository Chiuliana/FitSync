package com.fitsync.training.domain;

import com.fitsync.sharedkernel.ValueObject;
import java.util.Objects;
import java.util.UUID;

/**
 * The client who owns a workout session.
 * <p>
 * Training keeps its own id type instead of importing Identity's {@code UserId}: another module's domain is
 * internal to it, and modules are linked by ids only (specification, section 9). Both hold the same UUID.
 */
public record ClientId(UUID value) implements ValueObject {

    public ClientId {
        Objects.requireNonNull(value, "value must not be null");
    }

    @Override
    public String toString() {
        return value.toString();
    }
}
