package com.fitsync.coaching.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import com.fitsync.sharedkernel.Result;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/** The coach–client link: the coach invites, the client answers once (decision of week 5). */
class CoachClientTest {

    private static final CoachId MARIA = new CoachId(UUID.randomUUID());
    private static final ClientId ANA = new ClientId(UUID.randomUUID());
    private static final Instant MONDAY = Instant.parse("2026-12-07T09:00:00Z");
    private static final Instant TUESDAY = Instant.parse("2026-12-08T18:30:00Z");

    @Test
    void anInvitationWaitsForTheClient() {
        var link = CoachClient.invite(CoachClientId.newId(), MARIA, ANA, MONDAY);

        assertThat(link.status()).isEqualTo(LinkStatus.PENDING);
        assertThat(link.isActive()).isFalse();
        assertThat(link.invitedAt()).isEqualTo(MONDAY);
        assertThat(link.respondedAt()).isEmpty();
        assertThat(link.since()).isEmpty();
    }

    @Test
    void acceptingMakesTheCoachTheClientsCoachFromThatMoment() {
        var link = CoachClient.invite(CoachClientId.newId(), MARIA, ANA, MONDAY);

        assertThat(link.accept(TUESDAY)).isEqualTo(Result.success(link));
        assertThat(link.status()).isEqualTo(LinkStatus.ACTIVE);
        assertThat(link.isActive()).isTrue();
        assertThat(link.since()).hasValue(TUESDAY);
    }

    @Test
    void decliningEndsTheInvitationButIsNotALink() {
        var link = CoachClient.invite(CoachClientId.newId(), MARIA, ANA, MONDAY);

        link.decline(TUESDAY);

        assertThat(link.status()).isEqualTo(LinkStatus.DECLINED);
        assertThat(link.status().isLive()).isFalse();
        assertThat(link.respondedAt()).hasValue(TUESDAY);
        assertThat(link.since()).isEmpty();
    }

    @Test
    void withoutACoachAnActiveLinkEndsAndAWaitingInvitationCountsAsDeclined() {
        var active = CoachClient.invite(CoachClientId.newId(), MARIA, ANA, MONDAY);
        active.accept(MONDAY);
        var waiting = CoachClient.invite(CoachClientId.newId(), MARIA, ANA, MONDAY);

        assertThat(active.closeWithoutCoach(TUESDAY)).isTrue();
        assertThat(waiting.closeWithoutCoach(TUESDAY)).isTrue();

        assertThat(active.status()).isEqualTo(LinkStatus.ENDED);
        assertThat(active.endedAt()).hasValue(TUESDAY);
        assertThat(waiting.status()).isEqualTo(LinkStatus.DECLINED);
        assertThat(active.closeWithoutCoach(TUESDAY)).isFalse();                  // already closed: nothing to save
        assertThat(waiting.closeWithoutCoach(TUESDAY)).isFalse();
    }

    @Test
    void anInvitationIsAnsweredOnce() {
        var accepted = CoachClient.invite(CoachClientId.newId(), MARIA, ANA, MONDAY);
        accepted.accept(TUESDAY);
        var declined = CoachClient.invite(CoachClientId.newId(), MARIA, ANA, MONDAY);
        declined.decline(TUESDAY);

        assertThat(accepted.decline(TUESDAY)).isEqualTo(Result.failure(CoachingErrors.INVITATION_ANSWERED));
        assertThat(declined.accept(TUESDAY)).isEqualTo(Result.failure(CoachingErrors.INVITATION_ANSWERED));
        assertThat(accepted.status()).isEqualTo(LinkStatus.ACTIVE);
    }

    @Test
    void onlyAnActiveLinkCanBeEndedAndOnlyOnce() {
        var link = CoachClient.invite(CoachClientId.newId(), MARIA, ANA, MONDAY);
        assertThat(link.end(TUESDAY)).isEqualTo(Result.failure(CoachingErrors.LINK_NOT_ACTIVE));   // still an invitation
        link.accept(MONDAY);

        assertThat(link.end(TUESDAY)).isEqualTo(Result.success(link));

        assertThat(link.status()).isEqualTo(LinkStatus.ENDED);
        assertThat(link.status().isLive()).isFalse();
        assertThat(link.isActive()).isFalse();
        assertThat(link.endedAt()).hasValue(TUESDAY);
        assertThat(link.respondedAt()).hasValue(MONDAY);                                          // history stays
        assertThat(link.since()).isEmpty();
        assertThat(link.end(TUESDAY)).isEqualTo(Result.failure(CoachingErrors.LINK_NOT_ACTIVE));
        assertThatIllegalArgumentException().isThrownBy(() -> CoachClient.reconstitute(CoachClientId.newId(), MARIA,
                ANA, LinkStatus.ENDED, MONDAY, MONDAY, null));
    }

    @Test
    void onlyAnAnsweredLinkHasAnAnswerTime() {
        assertThatIllegalArgumentException().isThrownBy(() -> CoachClient.reconstitute(CoachClientId.newId(), MARIA,
                ANA, LinkStatus.PENDING, MONDAY, TUESDAY, null));
        assertThatIllegalArgumentException().isThrownBy(() -> CoachClient.reconstitute(CoachClientId.newId(), MARIA,
                ANA, LinkStatus.ACTIVE, MONDAY, null, null));
    }
}
