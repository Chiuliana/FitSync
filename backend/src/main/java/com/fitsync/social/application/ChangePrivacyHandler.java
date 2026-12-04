package com.fitsync.social.application;

import com.fitsync.sharedkernel.Choices;
import com.fitsync.sharedkernel.CommandHandler;
import com.fitsync.sharedkernel.Result;
import com.fitsync.social.domain.DataType;
import com.fitsync.social.domain.PrivacySettingsRepository;
import com.fitsync.social.domain.SocialErrors;
import com.fitsync.social.domain.UserId;
import com.fitsync.social.domain.Visibility;
import java.util.EnumMap;
import java.util.Map;

/**
 * FR-20: change the visibility of some kinds of data. All or nothing: every name is checked first, and if one kind
 * of data or one level is unknown, the first problem is returned and nothing changes.
 */
public final class ChangePrivacyHandler implements CommandHandler<ChangePrivacyCommand, Result<PrivacyView>> {

    private final PrivacySettingsRepository settings;

    public ChangePrivacyHandler(PrivacySettingsRepository settings) {
        this.settings = settings;
    }

    @Override
    public Class<ChangePrivacyCommand> commandType() {
        return ChangePrivacyCommand.class;
    }

    @Override
    public Result<PrivacyView> handle(ChangePrivacyCommand command) {
        var changes = new EnumMap<DataType, Visibility>(DataType.class);
        var requested = command.visibility() == null ? Map.<String, String>of() : command.visibility();
        for (var entry : requested.entrySet()) {
            var type = Choices.parse(DataType.class, entry.getKey(), SocialErrors.DATA_TYPE_UNKNOWN);
            var level = Choices.parse(Visibility.class, entry.getValue(), SocialErrors.VISIBILITY_UNKNOWN);
            var problem = Result.firstFailure(type, level);                     // the kind of data is checked first
            if (problem.isPresent()) {
                return Result.failure(problem.get());
            }
            changes.put(type.orElseThrow(), level.orElseThrow());
        }
        var mine = settings.findByUser(new UserId(command.userId()));
        changes.forEach(mine::change);
        settings.save(mine);
        return Result.success(PrivacyView.of(mine));
    }
}
