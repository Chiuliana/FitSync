package com.fitsync.notification.application;

import com.fitsync.notification.domain.Channel;
import com.fitsync.notification.domain.NotificationErrors;
import com.fitsync.notification.domain.NotificationPreferenceRepository;
import com.fitsync.notification.domain.NotificationType;
import com.fitsync.notification.domain.UserId;
import com.fitsync.sharedkernel.CommandHandler;
import com.fitsync.sharedkernel.Result;
import java.util.Arrays;
import java.util.Map;

/**
 * Changes notification preferences (FR-25). All or nothing: when one name is unknown or a value is missing, nothing
 * changes, so the user never ends up with half of what they asked for.
 */
public final class UpdateNotificationPreferencesHandler
        implements CommandHandler<UpdateNotificationPreferencesCommand, Result<PreferencesView>> {

    private final NotificationPreferenceRepository preferences;

    public UpdateNotificationPreferencesHandler(NotificationPreferenceRepository preferences) {
        this.preferences = preferences;
    }

    @Override
    public Class<UpdateNotificationPreferencesCommand> commandType() {
        return UpdateNotificationPreferencesCommand.class;
    }

    @Override
    public Result<PreferencesView> handle(UpdateNotificationPreferencesCommand command) {
        Map<String, Map<String, Boolean>> changes = command.changes() == null ? Map.of() : command.changes();
        for (var entry : changes.entrySet()) {
            if (!isType(entry.getKey()) || entry.getValue() == null) {
                return Result.failure(NotificationErrors.PREFERENCE_UNKNOWN);
            }
            for (var channel : entry.getValue().entrySet()) {
                if (!isChannel(channel.getKey()) || channel.getValue() == null) {
                    return Result.failure(NotificationErrors.PREFERENCE_UNKNOWN);
                }
            }
        }
        var current = preferences.findFor(new UserId(command.userId()));
        changes.forEach((type, channels) -> channels.forEach((channel, on) ->
                current.set(NotificationType.valueOf(type), Channel.valueOf(channel), on)));
        preferences.save(current);
        return Result.success(PreferencesView.of(current));
    }

    private static boolean isType(String name) {
        return name != null && Arrays.stream(NotificationType.values()).anyMatch(type -> type.name().equals(name));
    }

    private static boolean isChannel(String name) {
        return name != null && Arrays.stream(Channel.values()).anyMatch(channel -> channel.name().equals(name));
    }
}
