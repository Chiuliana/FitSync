package com.fitsync.social.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

import com.fitsync.sharedkernel.Result;
import com.fitsync.social.domain.Challenge;
import com.fitsync.social.domain.ChallengeId;
import com.fitsync.social.domain.ChallengeRepository;
import com.fitsync.social.domain.Friendship;
import com.fitsync.social.domain.FriendshipId;
import com.fitsync.social.domain.FriendshipRepository;
import com.fitsync.social.domain.SocialErrors;
import com.fitsync.social.domain.UserDirectory;
import com.fitsync.social.domain.UserId;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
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

/** FR-22: creating, inviting to, joining, cancelling and listing challenges. */
class ChallengeHandlersTest {

    private static final UUID ANA = UUID.randomUUID();
    private static final UUID DAN = UUID.randomUUID();
    private static final UUID EVE = UUID.randomUUID();
    private static final Map<UUID, String> EMAILS = Map.of(ANA, "ana@example.com", DAN, "dan@example.com",
            EVE, "eve@example.com");
    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-12-15T10:00:00Z"), ZoneOffset.UTC);
    private static final LocalDate START = LocalDate.of(2026, 12, 21);

    private final InMemoryChallenges challenges = new InMemoryChallenges();
    private final InMemoryFriendships friendships = new InMemoryFriendships();
    private final UserDirectory users = new UserDirectory() {
        @Override
        public Optional<UserId> findClientByEmail(String email) {
            return Optional.empty();
        }

        @Override
        public Map<UUID, String> emailsOf(Set<UUID> ids) {
            return EMAILS.entrySet().stream().filter(e -> ids.contains(e.getKey()))
                    .collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue));
        }
    };
    private final CreateChallengeHandler create = new CreateChallengeHandler(challenges, users, CLOCK);
    private final InviteToChallengeHandler invite = new InviteToChallengeHandler(challenges, friendships, users);
    private final JoinChallengeHandler join = new JoinChallengeHandler(challenges, users);
    private final CancelChallengeHandler cancel = new CancelChallengeHandler(challenges, users);
    private final GetChallengesHandler list = new GetChallengesHandler(challenges, users);

    ChallengeHandlersTest() {
        befriend(ANA, DAN);
    }

    @Test
    void anaCreatesInvitesDanAndDanJoins() {
        var created = create.handle(new CreateChallengeCommand(ANA, 12, 30, START)).orElseThrow();

        assertThat(created.status()).isEqualTo("DRAFT");
        assertThat(created.type()).isEqualTo("WORKOUT_COUNT");
        assertThat(created.workouts()).isEqualTo(12);
        assertThat(created.days()).isEqualTo(30);
        assertThat(created.startDate()).isEqualTo(START);
        assertThat(created.endDate()).isEqualTo(LocalDate.of(2027, 1, 19));
        assertThat(created.creatorId()).isEqualTo(ANA);
        assertThat(created.createdAt()).isEqualTo(CLOCK.instant());

        var invited = invite.handle(new InviteToChallengeCommand(ANA, created.id(), DAN)).orElseThrow();
        assertThat(invited.status()).isEqualTo("INVITING");

        var joined = join.handle(new JoinChallengeCommand(DAN, created.id())).orElseThrow();
        assertThat(joined.participants()).extracting(ChallengeView.Participant::email,
                ChallengeView.Participant::status, ChallengeView.Participant::workouts,
                ChallengeView.Participant::reachedGoal).containsExactly(
                tuple("ana@example.com", "JOINED", 0, false),
                tuple("dan@example.com", "JOINED", 0, false));
        assertThat(create.commandType()).isEqualTo(CreateChallengeCommand.class);
        assertThat(invite.commandType()).isEqualTo(InviteToChallengeCommand.class);
        assertThat(join.commandType()).isEqualTo(JoinChallengeCommand.class);
        assertThat(cancel.commandType()).isEqualTo(CancelChallengeCommand.class);
    }

    @Test
    void creationChecksTheGoalAndTheStartDate() {
        assertThat(create.handle(new CreateChallengeCommand(ANA, 0, 30, START)))
                .isEqualTo(Result.failure(SocialErrors.CHALLENGE_GOAL_INVALID));
        assertThat(create.handle(new CreateChallengeCommand(ANA, 12, 30, null)))
                .isEqualTo(Result.failure(SocialErrors.CHALLENGE_START_MISSING));
        assertThat(create.handle(new CreateChallengeCommand(ANA, 12, 30, LocalDate.of(2026, 12, 14))))
                .isEqualTo(Result.failure(SocialErrors.CHALLENGE_START_IN_PAST));
        assertThat(create.handle(new CreateChallengeCommand(ANA, 12, 30, LocalDate.of(2026, 12, 15))).isSuccess())
                .isTrue();                                                          // today is fine
        assertThat(challenges.saved).hasSize(1);
    }

    @Test
    void onlyAcceptedFriendsCanBeInvited() {
        var id = create.handle(new CreateChallengeCommand(ANA, 12, 30, START)).orElseThrow().id();
        friendships.save(Friendship.request(FriendshipId.newId(), new UserId(ANA), new UserId(EVE),
                CLOCK.instant()).orElseThrow());                                     // still waiting

        assertThat(invite.handle(new InviteToChallengeCommand(ANA, id, EVE)))
                .isEqualTo(Result.failure(SocialErrors.CHALLENGE_NOT_FRIEND));
        assertThat(invite.handle(new InviteToChallengeCommand(ANA, id, null)))
                .isEqualTo(Result.failure(SocialErrors.CHALLENGE_NOT_FRIEND));
        assertThat(invite.handle(new InviteToChallengeCommand(ANA, id, ANA)))
                .isEqualTo(Result.failure(SocialErrors.CHALLENGE_INVITE_SELF));
        assertThat(list.handle(ANA).getFirst().status()).isEqualTo("DRAFT");        // nothing changed
    }

    @Test
    void aChallengeYouAreNotInIsNotFound() {
        var id = create.handle(new CreateChallengeCommand(ANA, 12, 30, START)).orElseThrow().id();

        assertThat(join.handle(new JoinChallengeCommand(EVE, id)))
                .isEqualTo(Result.failure(SocialErrors.CHALLENGE_NOT_FOUND));
        assertThat(cancel.handle(new CancelChallengeCommand(EVE, id)))
                .isEqualTo(Result.failure(SocialErrors.CHALLENGE_NOT_FOUND));
        assertThat(invite.handle(new InviteToChallengeCommand(EVE, id, ANA)))
                .isEqualTo(Result.failure(SocialErrors.CHALLENGE_NOT_FOUND));
        assertThat(join.handle(new JoinChallengeCommand(ANA, UUID.randomUUID())))
                .isEqualTo(Result.failure(SocialErrors.CHALLENGE_NOT_FOUND));
    }

    @Test
    void theStageDecidesAndARefusalSavesNothing() {
        var id = create.handle(new CreateChallengeCommand(ANA, 12, 30, START)).orElseThrow().id();
        invite.handle(new InviteToChallengeCommand(ANA, id, DAN)).orElseThrow();

        assertThat(cancel.handle(new CancelChallengeCommand(DAN, id)))
                .isEqualTo(Result.failure(SocialErrors.CHALLENGE_NOT_CREATOR));
        assertThat(cancel.handle(new CancelChallengeCommand(ANA, id)).orElseThrow().status()).isEqualTo("CANCELLED");

        var saves = challenges.saves;
        assertThat(join.handle(new JoinChallengeCommand(DAN, id)))
                .isEqualTo(Result.failure(SocialErrors.CHALLENGE_JOIN_CLOSED));
        assertThat(challenges.saves).isEqualTo(saves);
    }

    @Test
    void listsTheChallengesTheClientIsInTheLatestFirst() {
        assertThat(list.handle(DAN)).isEmpty();
        var first = create.handle(new CreateChallengeCommand(ANA, 12, 30, START)).orElseThrow().id();
        invite.handle(new InviteToChallengeCommand(ANA, first, DAN)).orElseThrow();
        create.handle(new CreateChallengeCommand(EVE, 5, 7, START)).orElseThrow();  // not Dan's

        assertThat(list.handle(DAN)).extracting(ChallengeView::id).containsExactly(first);
        assertThat(list.handle(ANA)).hasSize(1);
    }

    private void befriend(UUID one, UUID other) {
        var friendship = Friendship.request(FriendshipId.newId(), new UserId(one), new UserId(other), CLOCK.instant())
                .orElseThrow();
        friendship.accept(new UserId(other), CLOCK.instant()).orElseThrow();
        friendships.save(friendship);
    }

    private static final class InMemoryChallenges implements ChallengeRepository {
        final Map<ChallengeId, Challenge> saved = new LinkedHashMap<>();
        int saves;

        @Override
        public void save(Challenge challenge) {
            saved.put(challenge.id(), challenge);
            saves++;
        }

        @Override
        public Optional<Challenge> findById(ChallengeId id) {
            return Optional.ofNullable(saved.get(id));
        }

        @Override
        public List<Challenge> findByUser(UserId user) {
            return saved.values().stream().filter(c -> c.involves(user))
                    .sorted(Comparator.comparing(Challenge::createdAt).reversed()).toList();
        }
    }

    private static final class InMemoryFriendships implements FriendshipRepository {
        final Map<FriendshipId, Friendship> saved = new LinkedHashMap<>();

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
            return saved.values().stream().filter(f -> f.involves(user)).toList();
        }
    }
}
