package com.fitsync.sharedkernel;

import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * GDPR (FR-30, NFR-03): each module that keeps a user's personal data implements this port in its infrastructure.
 * Identity collects every implementation, so it can export or erase a whole account without knowing any other
 * module's tables, and no module depends on another for it. Framework-free on purpose, like the rest of the kernel.
 */
public interface PersonalData {

    /** The module's name, the key of its part in the export. */
    String module();

    /** The user's data in this module: one list of rows per kind of data, e.g. "workouts". */
    Map<String, List<Map<String, Object>>> export(UUID userId);

    /** Deletes everything this module keeps about the user, and their part in data shared with others. */
    void erase(UUID userId);
}
