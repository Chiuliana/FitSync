/**
 * Reporting module.
 * <p>
 * Dashboard, reports and CSV export; only reads data from other modules (FR-26 to FR-28).
 * <p>
 * Other modules may use only the {@code contracts} package and the events it publishes;
 * every other package of this module is internal.
 */
@ApplicationModule(displayName = "Reporting")
package com.fitsync.reporting;

import org.springframework.modulith.ApplicationModule;
