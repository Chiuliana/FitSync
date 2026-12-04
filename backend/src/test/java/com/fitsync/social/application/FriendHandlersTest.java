package com.fitsync.social.application;

import com.fitsync.social.domain.NoBlocks;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

import com.fitsync.sharedkernel.DomainError;
import com.fitsync.sharedkernel.Result;
import com.fitsync.social.domain.Friendship;
import com.fitsync.social.domain.FriendshipId;
import com.fitsync.social.domain.FriendshipRepository;
import com.fitsync.social.domain.SocialErrors;
import com.fitsync.social.domain.UserDirectory;
import com.fitsync.social.domain.UserId;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;

/** FR-19: sending, answering and listing friend requests. */
class FriendHandlersTest {

    private static final UUID ANA = UUID.randomUUID();
    private static final UUID DAN = UUID.randomUUID();
    private static final UUID EVE = UUID.randomUUID();
    private static final Map<String, UUID> CLIENTS = Map.of("ana@example.com", ANA, "dan@example.com", DAN,
            "eve@example.com", EVE);
    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-12-14T10:00:00Z"), ZoneOffset.UTC);

    private final InMemoryFriendships friendships = new InMemoryFriendships();
    private final UserDirectory users = new UserDirectory() {
        @Override
        public Optional<UserId> findClientByEmail(String email) {
            return Optional.ofNullable(CLIENTS.get(email)).map(UserId::new);
        }

        @Override
        public Map<UUID, String> emailsOf(Set<UUID> ids) {
            return CLIENTS.entrySet().stream().filter(e -> ids.contains(e.getValue()))
                    .collect(Collectors.toMap(Map.Entry::getValue, Map.Entry::getKey));
        }
    };
    private final SendFriendRequestHandler send = new SendFriendRequestHandler(friendships, users, CLOCK, NoBlocks.INSTANCE);
    private final AnswerFriendRequestHandler answer = new AnswerFriendRequestHandler(friendships, users, CLOCK);
    private final GetFriendsHandler list = new GetFriendsHandler(friendships, users);

    @Test
    void aRequestIsSentByEmailAndAcceptedByTheOtherPerson() {
        var sent = send.handle(new SendFriendRequestCommand(ANA, "dan@example.com")).orElseThrow();

        assertThat(sent.friendId()).isEqualTo(DAN);
        assertThat(sent.friendEmail()).isEqualTo("dan@example.com");
        assertThat(sent.status()).isEqualTo("PENDING");
        assertThat(sent.direction()).isEqualTo("SENT");
        assertThat(sent.requestedAt()).isEqualTo(CLOCK.instant());

        var accepted = answer.handle(new AnswerFriendRequestCommand(DAN, sent.id(), "accept")).orElseThrow();

        assertThat(accepted.status()).isEqualTo("ACCEPTED");
        assertThat(accepted.friendEmail()).isEqualTo("ana@example.com");          // seen from Dan
        assertThat(accepted.direction()).isEqualTo("RECEIVED");
        assertThat(accepted.respondedAt()).isEqualTo(CLOCK.instant());
        assertThat(send.commandType()).isEqualTo(SendFriendRequestCommand.class);
        assertThat(answer.commandType()).isEqualTo(AnswerFriendRequestCommand.class);
    }

    @Test
    void refusesAnUnknownEmailOneselfAndASecondRequestInEitherDirection() {
        assertRefused(new SendFriendRequestCommand(ANA, "nobody@example.com"), SocialErrors.USER_NOT_FOUND);
        assertRefused(new SendFriendRequestCommand(ANA, "ana@example.com"), SocialErrors.CANNOT_BEFRIEND_SELF);
        send.handle(new SendFriendRequestCommand(ANA, "dan@example.com")).orElseThrow();

        assertRefused(new SendFriendRequestCommand(ANA, "dan@example.com"), SocialErrors.FRIENDSHIP_EXISTS);
        assertRefused(new SendFriendRequestCommand(DAN, "ana@example.com"), SocialErrors.FRIENDSHIP_EXISTS);
        assertThat(friendships.saved).hasSize(1);
    }

    @Test
    void afterANoTheyMayAskAgain() {
        var sent = send.handle(new SendFriendRequestCommand(ANA, "dan@example.com")).orElseThrow();
        answer.handle(new AnswerFriendRequestCommand(DAN, sent.id(), "REJECT")).orElseThrow();

        assertThat(send.handle(new SendFriendRequestCommand(DAN, "ana@example.com")).isSuccess()).isTrue();
    }

    @Test
    void onlyTheAddresseeAnswersOnceWithAKnownAnswer() {
        var sent = send.handle(new SendFriendRequestCommand(ANA, "dan@example.com")).orElseThrow();

        assertThat(answer.handle(new AnswerFriendRequestCommand(ANA, sent.id(), "ACCEPT")))
                .isEqualTo(Result.failure(SocialErrors.FRIEND_REQUEST_NOT_FOUND));
        assertThat(answer.handle(new AnswerFriendRequestCommand(EVE, sent.id(), "ACCEPT")))
                .isEqualTo(Result.failure(SocialErrors.FRIEND_REQUEST_NOT_FOUND));
        assertThat(answer.handle(new AnswerFriendRequestCommand(DAN, UUID.randomUUID(), "ACCEPT")))
                .isEqualTo(Result.failure(SocialErrors.FRIEND_REQUEST_NOT_FOUND));
        assertThat(answer.handle(new AnswerFriendRequestCommand(DAN, sent.id(), "MAYBE")))
                .isEqualTo(Result.failure(SocialErrors.ANSWER_UNKNOWN));

        answer.handle(new AnswerFriendRequestCommand(DAN, sent.id(), "ACCEPT")).orElseThrow();
        assertThat(answer.handle(new AnswerFriendRequestCommand(DAN, sent.id(), "REJECT")))
                .isEqualTo(Result.failure(SocialErrors.FRIEND_REQUEST_ANSWERED));
    }

    @Test
    void listsFriendsAndWaitingRequestsButNotRejectedOnes() {
        assertThat(list.handle(ANA)).isEmpty();
        var toDan = send.handle(new SendFriendRequestCommand(ANA, "dan@example.com")).orElseThrow();
        var fromEve = send.handle(new SendFriendRequestCommand(EVE, "ana@example.com")).orElseThrow();
        answer.handle(new AnswerFriendRequestCommand(DAN, toDan.id(), "ACCEPT")).orElseThrow();

        assertThat(list.handle(ANA)).extracting(FriendshipView::friendEmail, FriendshipView::status,
                FriendshipView::direction).containsExactlyInAnyOrder(
                tuple("dan@example.com", "ACCEPTED", "SENT"),
                tuple("eve@example.com", "PENDING", "RECEIVED"));

        answer.handle(new AnswerFriendRequestCommand(ANA, fromEve.id(), "REJECT")).orElseThrow();
        assertThat(list.handle(ANA)).extracting(FriendshipView::friendEmail).containsExactly("dan@example.com");
    }

    private void assertRefused(SendFriendRequestCommand command, DomainError error) {
        assertThat(send.handle(command)).isEqualTo(Result.failure(error));
    }

    private static final class InMemoryFriendships implements FriendshipRepository {
        final Map<FriendshipId, Friendship> saved = new LinkedHashMap<>();

        @Override
        public void delete(FriendshipId id) {
            saved.remove(id);
        }

        @Override
        public void save(Friendship friendship) {
            saved.put(friendship.id(), friendship);
        }

        @Override
        public Optional<Friendship> findById(FriendshipId id) {
            return Optional.ofNullable(saved.get(id));
        }

        @Override
        public Optional<Friendship> findLiveBetween(UserId one, UserId other) {
            return saved.values().stream()
                    .filter(f -> f.status().isLive() && f.involves(one) && f.involves(other)).findFirst();
        }

        @Override
        public List<Friendship> findByUser(UserId user) {
            return saved.values().stream().filter(f -> f.involves(user))
                    .sorted(Comparator.comparing(Friendship::requestedAt).reversed()).toList();
        }
    }
}
