package com.fitsync.coaching.application;

import com.fitsync.sharedkernel.Command;
import com.fitsync.sharedkernel.Result;
import java.math.BigDecimal;
import java.util.UUID;

/**
 * The coach approves, modifies or blocks a client's progression suggestion (FR-18). {@code weightKg} and
 * {@code targetReps} are needed only with {@code MODIFY}.
 */
public record ReviewClientSuggestionCommand(UUID coachId, UUID clientId, UUID suggestionId, String decision,
                                            BigDecimal weightKg, Integer targetReps)
        implements Command<Result<ClientSuggestionView>> {
}
