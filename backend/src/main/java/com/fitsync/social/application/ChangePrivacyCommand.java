package com.fitsync.social.application;

import com.fitsync.sharedkernel.Command;
import com.fitsync.sharedkernel.Result;
import java.util.Map;
import java.util.UUID;

/**
 * A client changes who may see some kinds of their data (FR-20).
 *
 * @param visibility the new level of each kind of data to change, e.g. {@code {"WEIGHT": "FRIENDS"}}; kinds that are
 *                   not listed keep their level
 */
public record ChangePrivacyCommand(UUID userId, Map<String, String> visibility)
        implements Command<Result<PrivacyView>> {
}
