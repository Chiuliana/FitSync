package com.fitsync.coaching.application;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitsync.coaching.domain.ClientId;
import com.fitsync.coaching.domain.ClientSuggestion;
import com.fitsync.coaching.domain.CoachClient;
import com.fitsync.coaching.domain.CoachClientId;
import com.fitsync.coaching.domain.CoachClientRepository;
import com.fitsync.coaching.domain.CoachId;
import com.fitsync.coaching.domain.CoachingErrors;
import com.fitsync.coaching.domain.SuggestionReviews;
import com.fitsync.coaching.domain.UserDirectory;
import com.fitsync.sharedkernel.DomainError;
import com.fitsync.sharedkernel.Result;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;

/** FR-18, Coaching's half: only the client's active coach reviews, and sees the queue of their active clients. */
class SuggestionReviewHandlersTest {

    private static final UUID MARIA = UUID.randomUUID();
    private static final UUID ANA = UUID.randomUUID();
    private static final UUID DAN = UUID.randomUUID();
    private static final Instant NOW = Instant.parse("2026-12-08T18:00:00Z");

    private final Map<CoachClientId, CoachClient> links = new LinkedHashMap<>();
    private final FakeReviews reviews = new FakeReviews();
    private final UserDirectory users = new UserDirectory() {
        @Override
        public Optional<ClientId> findClientByEmail(String email) {
            return Optional.empty();
        }

        @Override
        public Map<UUID, String> emailsOf(Set<UUID> ids) {
            return ids.stream().collect(Collectors.toMap(id -> id, id -> (id.equals(ANA) ? "ana" : "dan")
                    + "@example.com"));
        }
    };
    private final ReviewClientSuggestionHandler review =
            new ReviewClientSuggestionHandler(new LinkFake(), reviews, users);
    private final GetSuggestionQueueHandler queue = new GetSuggestionQueueHandler(new LinkFake(), reviews, users);

    @Test
    void theActiveCoachReviewsAndTheReviewIsTrainings() {
        link(MARIA, ANA, true);

        var reviewed = review.handle(command(MARIA, ANA, "MODIFY")).orElseThrow();

        assertThat(reviewed.clientEmail()).isEqualTo("ana@example.com");
        assertThat(reviewed.status()).isEqualTo("MODIFY");
        assertThat(reviewed.weightKg()).isEqualByComparingTo("80");
        assertThat(reviews.reviewed).containsExactly(new ClientId(ANA));
        assertThat(review.commandType()).isEqualTo(ReviewClientSuggestionCommand.class);
    }

    @Test
    void anyoneElseIsToldTheClientIsNotTheirs() {
        link(MARIA, ANA, false);                                                      // invited, not accepted
        link(UUID.randomUUID(), DAN, true);                                           // another coach's client

        assertThat(review.handle(command(MARIA, ANA, "APPROVE")))
                .isEqualTo(Result.failure(CoachingErrors.CLIENT_NOT_COACHED));
        assertThat(review.handle(command(MARIA, DAN, "APPROVE")))
                .isEqualTo(Result.failure(CoachingErrors.CLIENT_NOT_COACHED));
        assertThat(review.handle(command(MARIA, UUID.randomUUID(), "APPROVE")))
                .isEqualTo(Result.failure(CoachingErrors.CLIENT_NOT_COACHED));
        assertThat(reviews.reviewed).isEmpty();
    }

    @Test
    void trainingsRefusalIsPassedOnAsItIs() {
        link(MARIA, ANA, true);
        var refusal = new DomainError("training.suggestion.already-reviewed", "Already reviewed");
        reviews.refusal = refusal;

        assertThat(review.handle(command(MARIA, ANA, "BLOCK"))).isEqualTo(Result.failure(refusal));
    }

    @Test
    void theQueueHoldsTheSuggestionsOfActiveClientsOnly() {
        link(MARIA, ANA, true);
        link(MARIA, DAN, false);

        assertThat(queue.handle(MARIA)).extracting(ClientSuggestionView::clientEmail)
                .containsExactly("ana@example.com");
        assertThat(reviews.askedFor).containsExactly(List.of(new ClientId(ANA)));
        assertThat(queue.handle(UUID.randomUUID())).isEmpty();                         // a coach with no clients
        assertThat(reviews.askedFor).hasSize(1);                                       // Training is not even asked
    }

    private void link(UUID coach, UUID client, boolean accepted) {
        var link = CoachClient.invite(CoachClientId.newId(), new CoachId(coach), new ClientId(client), NOW);
        if (accepted) {
            link.accept(NOW);
        }
        links.put(link.id(), link);
    }

    private static ReviewClientSuggestionCommand command(UUID coach, UUID client, String decision) {
        return new ReviewClientSuggestionCommand(coach, client, UUID.randomUUID(), decision, new BigDecimal("80"), 6);
    }

    /** Stands in for Training: echoes the decision as the status. */
    private static final class FakeReviews implements SuggestionReviews {
        final List<ClientId> reviewed = new ArrayList<>();
        final List<List<ClientId>> askedFor = new ArrayList<>();
        DomainError refusal;

        @Override
        public List<ClientSuggestion> proposedFor(Collection<ClientId> clients) {
            askedFor.add(List.copyOf(clients));
            return clients.stream().map(client -> suggestion(client, UUID.randomUUID(), "PROPOSED", null, null))
                    .toList();
        }

        @Override
        public Result<ClientSuggestion> review(ClientId client, UUID suggestionId, String decision,
                                               BigDecimal weightKg, Integer targetReps) {
            if (refusal != null) {
                return Result.failure(refusal);
            }
            reviewed.add(client);
            return Result.success(suggestion(client, suggestionId, decision, weightKg, targetReps));
        }

        private static ClientSuggestion suggestion(ClientId client, UUID id, String status, BigDecimal kg,
                                                   Integer reps) {
            return new ClientSuggestion(id, client, UUID.randomUUID(), "Bench", new BigDecimal("82.5"), 5,
                    "INCREASE", status, kg, reps, NOW, null);
        }
    }

    private final class LinkFake implements CoachClientRepository {
        @Override
        public void save(CoachClient link) {
            links.put(link.id(), link);
        }

        @Override
        public Optional<CoachClient> findById(CoachClientId id) {
            return Optional.ofNullable(links.get(id));
        }

        @Override
        public List<CoachClient> findByCoach(CoachId coach) {
            return links.values().stream().filter(link -> link.coachId().equals(coach)).toList();
        }

        @Override
        public List<CoachClient> findByClient(ClientId client) {
            return links.values().stream().filter(link -> link.clientId().equals(client)).toList();
        }

        @Override
        public Optional<CoachClient> findLive(CoachId coach, ClientId client) {
            return Optional.empty();
        }

        @Override
        public Optional<CoachClient> findActiveByClient(ClientId client) {
            return links.values().stream().filter(link -> link.clientId().equals(client) && link.isActive())
                    .findFirst();
        }
    }
}
