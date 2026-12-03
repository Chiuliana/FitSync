package com.fitsync.coaching.application;

import com.fitsync.coaching.domain.ClientId;
import com.fitsync.coaching.domain.CoachClientRepository;
import com.fitsync.coaching.domain.CoachId;
import com.fitsync.coaching.domain.CoachingErrors;
import com.fitsync.coaching.domain.SuggestionReviews;
import com.fitsync.coaching.domain.UserDirectory;
import com.fitsync.sharedkernel.CommandHandler;
import com.fitsync.sharedkernel.Result;
import java.util.Set;

/**
 * FR-18: a coach reviews one of their client's suggestions. Only the client's active coach may: anybody else is told
 * the client is not theirs, without learning whether the client or the suggestion exists. The review itself is
 * Training's, in the same transaction.
 */
public final class ReviewClientSuggestionHandler
        implements CommandHandler<ReviewClientSuggestionCommand, Result<ClientSuggestionView>> {

    private final CoachClientRepository links;
    private final SuggestionReviews reviews;
    private final UserDirectory users;

    public ReviewClientSuggestionHandler(CoachClientRepository links, SuggestionReviews reviews, UserDirectory users) {
        this.links = links;
        this.reviews = reviews;
        this.users = users;
    }

    @Override
    public Class<ReviewClientSuggestionCommand> commandType() {
        return ReviewClientSuggestionCommand.class;
    }

    @Override
    public Result<ClientSuggestionView> handle(ReviewClientSuggestionCommand command) {
        var client = new ClientId(command.clientId());
        var coached = links.findActiveByClient(client)
                .filter(link -> link.coachId().equals(new CoachId(command.coachId())));
        if (coached.isEmpty()) {
            return Result.failure(CoachingErrors.CLIENT_NOT_COACHED);
        }
        return reviews.review(client, command.suggestionId(), command.decision(), command.weightKg(),
                        command.targetReps())
                .map(reviewed -> ClientSuggestionView.of(reviewed,
                        users.emailsOf(Set.of(client.value())).get(client.value())));
    }
}
