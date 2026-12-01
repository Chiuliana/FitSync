/**
 * Identity & Access module.
 * <p>
 * Accounts, roles, JWT authentication and the user profile (FR-01, FR-02, FR-03).
 * <p>
 * Other modules may use only the {@code contracts} package and the events it publishes;
 * every other package of this module is internal.
 */
@ApplicationModule(displayName = "Identity & Access")
package com.fitsync.identity;

import org.springframework.modulith.ApplicationModule;
