package com.fitsync.reporting.infrastructure;

import com.fitsync.coaching.contracts.CoachLinks;
import com.fitsync.reporting.domain.CoachRelation;
import com.fitsync.reporting.domain.UserId;
import org.springframework.stereotype.Component;

/** Implements {@link CoachRelation} with Coaching's public {@code CoachLinks} contract. */
@Component
class ReportingCoachRelation implements CoachRelation {

    private final CoachLinks links;

    ReportingCoachRelation(CoachLinks links) {
        this.links = links;
    }

    @Override
    public boolean isActiveCoachOf(UserId coach, UserId client) {
        return links.isActiveCoachOf(coach.value(), client.value());
    }
}
