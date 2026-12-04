package com.fitsync.coaching.infrastructure;

import com.fitsync.coaching.contracts.CoachLinks;
import com.fitsync.coaching.domain.ClientId;
import com.fitsync.coaching.domain.CoachClientRepository;
import com.fitsync.coaching.domain.CoachId;
import java.util.UUID;
import org.springframework.stereotype.Component;

/** Implements Coaching's public {@link CoachLinks} contract with the coach–client links it stores. */
@Component
class CoachLinksAdapter implements CoachLinks {

    private final CoachClientRepository links;

    CoachLinksAdapter(CoachClientRepository links) {
        this.links = links;
    }

    @Override
    public boolean isActiveCoachOf(UUID coachId, UUID clientId) {
        return links.findActiveByClient(new ClientId(clientId))
                .filter(link -> link.coachId().equals(new CoachId(coachId)))
                .isPresent();
    }
}
