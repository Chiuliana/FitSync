package com.fitsync.coaching.application;

import com.fitsync.coaching.domain.ClientId;
import com.fitsync.coaching.domain.CoachClient;
import com.fitsync.coaching.domain.CoachClientRepository;
import com.fitsync.coaching.domain.CoachId;
import com.fitsync.coaching.domain.SuggestionReviews;
import com.fitsync.coaching.domain.UserDirectory;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

/** FR-18: the suggestions of the coach's active clients still waiting for a review, the oldest first. */
public final class GetSuggestionQueueHandler {

    private final CoachClientRepository links;
    private final SuggestionReviews reviews;
    private final UserDirectory users;

    public GetSuggestionQueueHandler(CoachClientRepository links, SuggestionReviews reviews, UserDirectory users) {
        this.links = links;
        this.reviews = reviews;
        this.users = users;
    }

    public List<ClientSuggestionView> handle(UUID coachId) {
        var clients = links.findByCoach(new CoachId(coachId)).stream().filter(CoachClient::isActive)
                .map(CoachClient::clientId).toList();
        if (clients.isEmpty()) {
            return List.of();
        }
        var emails = users.emailsOf(clients.stream().map(ClientId::value).collect(Collectors.toSet()));
        return reviews.proposedFor(clients).stream()
                .map(suggestion -> ClientSuggestionView.of(suggestion, emails.get(suggestion.clientId().value())))
                .toList();
    }
}
