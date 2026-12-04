package com.fitsync.social.infrastructure;

import com.fitsync.coaching.contracts.CoachLinks;
import com.fitsync.social.domain.CoachDirectory;
import com.fitsync.social.domain.UserId;
import org.springframework.stereotype.Component;

/** Implements {@link CoachDirectory} with Coaching's public {@code CoachLinks} contract. */
@Component
class SocialCoachingCoachDirectory implements CoachDirectory {

    private final CoachLinks links;

    SocialCoachingCoachDirectory(CoachLinks links) {
        this.links = links;
    }

    @Override
    public boolean isCoachOf(UserId coach, UserId client) {
        return links.isActiveCoachOf(coach.value(), client.value());
    }
}
