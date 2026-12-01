/**
 * Shared kernel: the small set of building blocks every module may use
 * (base types for entities, value objects and domain events, the command and event dispatcher, Result).
 * <p>
 * It must stay framework-free so that each module's {@code domain} layer can depend on it.
 */
@ApplicationModule(displayName = "Shared Kernel")
package com.fitsync.sharedkernel;

import org.springframework.modulith.ApplicationModule;
