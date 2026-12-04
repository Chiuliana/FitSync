package com.fitsync.notification.application;

import com.fitsync.sharedkernel.Command;
import com.fitsync.sharedkernel.Result;
import java.util.Map;
import java.util.UUID;

/**
 * Use case FR-25: turn switches on or off. Only the switches named change; the others keep their position.
 *
 * @param changes type → channel → on, e.g. {@code {"PERSONAL_RECORD": {"EMAIL": false}}}
 */
public record UpdateNotificationPreferencesCommand(UUID userId, Map<String, Map<String, Boolean>> changes)
        implements Command<Result<PreferencesView>> {
}
