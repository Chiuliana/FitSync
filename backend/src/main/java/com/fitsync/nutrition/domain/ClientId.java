package com.fitsync.nutrition.domain;

import com.fitsync.sharedkernel.ValueObject;
import java.util.Objects;
import java.util.UUID;

/**
 * The client who owns a recipe, a meal or a water entry. It holds the same UUID as the user in the Identity module,
 * but is Nutrition's own type: modules are linked by ids only (specification, section 9).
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
