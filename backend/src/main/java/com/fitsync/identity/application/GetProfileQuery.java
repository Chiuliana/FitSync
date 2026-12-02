package com.fitsync.identity.application;

import java.util.UUID;

/** Read the profile of the logged-in user; {@code userId} comes from the access token (NFR-02). */
public record GetProfileQuery(UUID userId) {
}
