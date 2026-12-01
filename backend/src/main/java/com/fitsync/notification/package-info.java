/**
 * Notification module.
 * <p>
 * In-app and email notifications; only consumes events from other modules (FR-24).
 * <p>
 * Other modules may use only the {@code contracts} package and the events it publishes;
 * every other package of this module is internal.
 */
@ApplicationModule(displayName = "Notification")
package com.fitsync.notification;

import org.springframework.modulith.ApplicationModule;
