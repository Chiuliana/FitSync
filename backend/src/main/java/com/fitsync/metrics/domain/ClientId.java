package com.fitsync.metrics.domain;

import com.fitsync.sharedkernel.ValueObject;
import java.util.Objects;
import java.util.UUID;

/**
 * The client whose body weight it is. It holds the same UUID as the user in the Identity module, but is Body
 * Metrics' own type: modules are linked by ids only (specification, section 9).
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
