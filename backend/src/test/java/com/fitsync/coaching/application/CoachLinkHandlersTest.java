package com.fitsync.coaching.application;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitsync.coaching.domain.ClientId;
import com.fitsync.coaching.domain.CoachClient;
import com.fitsync.coaching.domain.CoachClientId;
import com.fitsync.coaching.domain.CoachClientRepository;
import com.fitsync.coaching.domain.CoachId;
import com.fitsync.coaching.domain.CoachingErrors;
import com.fitsync.coaching.domain.UserDirectory;
import com.fitsync.sharedkernel.Result;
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

/** Inviting a client and answering (decision of week 5: invite and accept). */
class CoachLinkHandlersTest {

    private static final UUID MARIA = UUID.randomUUID();
    private static final UUID IOAN = UUID.randomUUID();
    private static final UUID ANA = UUID.randomUUID();
    private static final UUID DAN = UUID.randomUUID();
    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-12-07T09:00:00Z"), ZoneOffset.UTC);

    private final Map<UUID, String> emails = Map.of(MARIA, "maria@coach.ro", IOAN, "ioan@coach.ro",
            ANA, "ana@example.com", DAN, "dan@example.com");
    private final Set<UUID> clients = Set.of(ANA, DAN);
    private final UserDirectory users = new UserDirectory() {
        @Override
        public Optional<ClientId> findClientByEmail(String email) {
            return emails.entrySet().stream().filter(entry -> entry.getValue().equals(email))
                    .map(Map.Entry::getKey).filter(clients::contains).map(ClientId::new).findFirst();
        }

        @Override
        public Map<UUID, String> emailsOf(Set<UUID> ids) {
            return ids.stream().filter(emails::containsKey).collect(Collectors.toMap(id -> id, emails::get));
        }
    };
    private final InMemoryLinks links = new InMemoryLinks();
    private final InviteClientHandler invite = new InviteClientHandler(links, users, CLOCK);
    private final AnswerInvitationHandler answer = new AnswerInvitationHandler(links, users, CLOCK);
    private final EndCoachLinkHandler end = new EndCoachLinkHandler(links, users, CLOCK);
    private final GetCoachLinksHandler get = new GetCoachLinksHandler(links, users);

    @Test
    void aCoachInvitesAClientByEmailAndTheClientAccepts() {
        var invitation = invite.handle(new InviteClientCommand(MARIA, "ana@example.com")).orElseThrow();

        assertThat(invitation.status()).isEqualTo("PENDING");
        assertThat(invitation.clientId()).isEqualTo(ANA);
        assertThat(invitation.coachEmail()).isEqualTo("maria@coach.ro");
        assertThat(invitation.clientEmail()).isEqualTo("ana@example.com");
        assertThat(get.forClient(ANA)).containsExactly(invitation);

        var accepted = answer.handle(new AnswerInvitationCommand(ANA, invitation.id(), true)).orElseThrow();

        assertThat(accepted.status()).isEqualTo("ACTIVE");
        assertThat(accepted.respondedAt()).isEqualTo(CLOCK.instant());
        assertThat(get.forCoach(MARIA)).extracting(CoachLinkView::status).containsExactly("ACTIVE");
    }

    @Test
    void onlyARegisteredClientCanBeInvitedAndOnlyOnceAtATime() {
        assertThat(invite.handle(new InviteClientCommand(MARIA, "nobody@example.com")))
                .isEqualTo(Result.failure(CoachingErrors.CLIENT_NOT_FOUND));
        assertThat(invite.handle(new InviteClientCommand(MARIA, "ioan@coach.ro")))       // a coach, not a client
                .isEqualTo(Result.failure(CoachingErrors.CLIENT_NOT_FOUND));

        var first = invite.handle(new InviteClientCommand(MARIA, "ana@example.com")).orElseThrow();
        assertThat(invite.handle(new InviteClientCommand(MARIA, "ana@example.com")))
                .isEqualTo(Result.failure(CoachingErrors.ALREADY_LINKED));

        answer.handle(new AnswerInvitationCommand(ANA, first.id(), false));             // "no" ...
        assertThat(invite.handle(new InviteClientCommand(MARIA, "ana@example.com")).isSuccess()).isTrue(); // ... ask again
    }

    @Test
    void onlyTheInvitedClientCanAnswerAndOnlyOnce() {
        var invitation = invite.handle(new InviteClientCommand(MARIA, "ana@example.com")).orElseThrow();

        assertThat(answer.handle(new AnswerInvitationCommand(DAN, invitation.id(), true)))
                .isEqualTo(Result.failure(CoachingErrors.INVITATION_NOT_FOUND));
        assertThat(answer.handle(new AnswerInvitationCommand(ANA, UUID.randomUUID(), true)))
                .isEqualTo(Result.failure(CoachingErrors.INVITATION_NOT_FOUND));
        answer.handle(new AnswerInvitationCommand(ANA, invitation.id(), true));
        assertThat(answer.handle(new AnswerInvitationCommand(ANA, invitation.id(), false)))
                .isEqualTo(Result.failure(CoachingErrors.INVITATION_ANSWERED));
    }

    @Test
    void aClientHasOneCoachAtATime() {
        var maria = invite.handle(new InviteClientCommand(MARIA, "ana@example.com")).orElseThrow();
        var ioan = invite.handle(new InviteClientCommand(IOAN, "ana@example.com")).orElseThrow();  // may invite
        answer.handle(new AnswerInvitationCommand(ANA, maria.id(), true));

        assertThat(answer.handle(new AnswerInvitationCommand(ANA, ioan.id(), true)))
                .isEqualTo(Result.failure(CoachingErrors.CLIENT_HAS_COACH));
        assertThat(answer.handle(new AnswerInvitationCommand(ANA, ioan.id(), false)).orElseThrow().status())
                .isEqualTo("DECLINED");                                                  // declining is still fine
    }

    @Test
    void eitherSideEndsTheCoachingAndTheClientIsFreeToTakeAnotherCoach() {
        var maria = invite.handle(new InviteClientCommand(MARIA, "ana@example.com")).orElseThrow();
        var ioan = invite.handle(new InviteClientCommand(IOAN, "ana@example.com")).orElseThrow();
        answer.handle(new AnswerInvitationCommand(ANA, maria.id(), true));

        assertThat(end.handle(new EndCoachLinkCommand(DAN, maria.id())))                 // not one of the two
                .isEqualTo(Result.failure(CoachingErrors.LINK_NOT_FOUND));
        var ended = end.handle(new EndCoachLinkCommand(ANA, maria.id())).orElseThrow();

        assertThat(ended.status()).isEqualTo("ENDED");
        assertThat(ended.endedAt()).isEqualTo(CLOCK.instant());
        assertThat(answer.handle(new AnswerInvitationCommand(ANA, ioan.id(), true)).isSuccess()).isTrue();
        assertThat(end.handle(new EndCoachLinkCommand(IOAN, ioan.id())).isSuccess()).isTrue();     // the coach, too
        assertThat(invite.handle(new InviteClientCommand(MARIA, "ana@example.com")).isSuccess()).isTrue(); // again
    }

    @Test
    void someoneWithNoLinksHasAnEmptyList() {
        assertThat(get.forCoach(UUID.randomUUID())).isEmpty();
    }

    private static final class InMemoryLinks implements CoachClientRepository {
        private final Map<CoachClientId, CoachClient> saved = new LinkedHashMap<>();

        @Override
        public void save(CoachClient link) {
            saved.put(link.id(), link);
        }

        @Override
        public Optional<CoachClient> findById(CoachClientId id) {
            return Optional.ofNullable(saved.get(id));
        }

        @Override
        public List<CoachClient> findByCoach(CoachId coach) {
            return latestFirst(saved.values().stream().filter(link -> link.coachId().equals(coach)).toList());
        }

        @Override
        public List<CoachClient> findByClient(ClientId client) {
            return latestFirst(saved.values().stream().filter(link -> link.clientId().equals(client)).toList());
        }

        @Override
        public Optional<CoachClient> findLive(CoachId coach, ClientId client) {
            return saved.values().stream().filter(link -> link.coachId().equals(coach)
                    && link.clientId().equals(client) && link.status().isLive()).findFirst();
        }

        @Override
        public Optional<CoachClient> findActiveByClient(ClientId client) {
            return saved.values().stream().filter(link -> link.clientId().equals(client) && link.isActive())
                    .findFirst();
        }

        private static List<CoachClient> latestFirst(List<CoachClient> found) {
            return found.stream().sorted(Comparator.comparing(CoachClient::invitedAt).reversed()).toList();
        }
    }
}
