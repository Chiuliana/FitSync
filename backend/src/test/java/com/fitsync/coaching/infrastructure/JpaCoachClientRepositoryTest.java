package com.fitsync.coaching.infrastructure;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fitsync.TestcontainersConfiguration;
import com.fitsync.coaching.domain.ClientId;
import com.fitsync.coaching.domain.CoachClient;
import com.fitsync.coaching.domain.CoachClientId;
import com.fitsync.coaching.domain.CoachId;
import com.fitsync.coaching.domain.LinkStatus;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;

/** The coach–client adapter against a real PostgreSQL. */
@SpringBootTest
@Import(TestcontainersConfiguration.class)
class JpaCoachClientRepositoryTest {

    private static final Instant MONDAY = Instant.parse("2026-12-07T09:00:00Z");
    private static final Instant TUESDAY = Instant.parse("2026-12-08T09:00:00Z");

    @Autowired
    JpaCoachClientRepository links;

    private final CoachId maria = new CoachId(UUID.randomUUID());
    private final CoachId ioan = new CoachId(UUID.randomUUID());
    private final ClientId ana = new ClientId(UUID.randomUUID());

    @Test
    void savesAnInvitationAndThenItsAnswer() {
        var link = CoachClient.invite(CoachClientId.newId(), maria, ana, MONDAY);
        links.save(link);
        assertThat(links.findLive(maria, ana)).hasValueSatisfying(found ->
                assertThat(found.status()).isEqualTo(LinkStatus.PENDING));
        assertThat(links.findActiveByClient(ana)).isEmpty();

        link.accept(TUESDAY);
        links.save(link);

        var found = links.findById(link.id()).orElseThrow();
        assertThat(found.status()).isEqualTo(LinkStatus.ACTIVE);
        assertThat(found.since()).hasValue(TUESDAY);
        assertThat(links.findActiveByClient(ana)).hasValue(found);
        assertThat(links.findByCoach(maria)).containsExactly(found);
        assertThat(links.findByClient(ana)).containsExactly(found);
    }

    @Test
    void listsTheLatestInvitationFirstAndADeclinedLinkIsNotLive() {
        var declined = CoachClient.invite(CoachClientId.newId(), maria, ana, MONDAY);
        declined.decline(MONDAY.plusSeconds(60));
        links.save(declined);
        var again = CoachClient.invite(CoachClientId.newId(), maria, ana, TUESDAY);
        links.save(again);

        assertThat(links.findByClient(ana)).containsExactly(again, declined);
        assertThat(links.findLive(maria, ana)).hasValue(again);
    }

    @Test
    void anEndedLinkStaysAsHistoryAndMakesRoomForAnotherCoach() {
        var ended = CoachClient.invite(CoachClientId.newId(), maria, ana, MONDAY);
        ended.accept(MONDAY);
        links.save(ended);
        ended.end(TUESDAY);
        links.save(ended);

        var found = links.findById(ended.id()).orElseThrow();
        assertThat(found.status()).isEqualTo(LinkStatus.ENDED);
        assertThat(found.endedAt()).hasValue(TUESDAY);
        assertThat(links.findActiveByClient(ana)).isEmpty();
        assertThat(links.findLive(maria, ana)).isEmpty();
        var next = CoachClient.invite(CoachClientId.newId(), ioan, ana, TUESDAY);
        next.accept(TUESDAY);
        links.save(next);
        assertThat(links.findActiveByClient(ana)).hasValue(next);
    }

    @Test
    void theDatabaseKeepsOneCoachPerClient() {
        var first = CoachClient.invite(CoachClientId.newId(), maria, ana, MONDAY);
        first.accept(TUESDAY);
        links.save(first);
        var second = CoachClient.invite(CoachClientId.newId(), ioan, ana, MONDAY);
        second.accept(TUESDAY);

        assertThatThrownBy(() -> links.save(second)).isInstanceOf(DataIntegrityViolationException.class);
    }
}
