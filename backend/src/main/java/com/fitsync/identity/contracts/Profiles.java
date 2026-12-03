package com.fitsync.identity.contracts;

import java.util.Optional;
import java.util.UUID;

/**
 * What other modules may ask Identity about a client's profile (FR-03). Implemented inside Identity; a reader depends
 * on this interface only, never on the module's classes.
 * <p>
 * Readers: Training, whose goal chooses the progression strategies (pattern 4, step 8), and Nutrition, whose calorie
 * target needs the whole profile (FR-12, step 9). Each asks through a port of its own, implemented by an adapter in its
 * {@code infrastructure}, so their domains never see Identity.
 */
public interface Profiles {

    /** The user's profile, or empty when they have not filled it in yet. */
    Optional<ClientProfile> find(UUID userId);
}
