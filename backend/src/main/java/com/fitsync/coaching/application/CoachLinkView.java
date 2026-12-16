package com.fitsync.coaching.application;

import com.fitsync.coaching.domain.CoachClient;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;

/** A coach–client link as the API shows it, to the coach and to the client, each seeing the other's email. */
public record CoachLinkView(UUID id, UUID coachId, String coachEmail, UUID clientId, String clientEmail,
                            String status, Instant invitedAt, Instant respondedAt, Instant endedAt) {

    static CoachLinkView of(CoachClient link, Map<UUID, String> emails) {
        var coach = link.coachId().value();
        var client = link.clientId().value();
        return new CoachLinkView(link.id().value(), coach, emails.get(coach), client, emails.get(client),
                link.status().name(), link.invitedAt(), link.respondedAt().orElse(null),
                link.endedAt().orElse(null));
    }
}
