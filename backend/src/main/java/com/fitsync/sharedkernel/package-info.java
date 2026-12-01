/**
 * Shared kernel: the small set of building blocks every module may use
 * (base types for entities, value objects and domain events, the command and event dispatcher, Result).
 * <p>
 * This base package must stay framework-free so that each module's {@code domain} layer can depend on it;
 * that is why it carries no Spring Modulith annotation (it is declared shared in {@code @Modulithic}
 * on {@code FitSyncApplication}). Only {@code sharedkernel.infrastructure} may use Spring.
 */
package com.fitsync.sharedkernel;
