package com.fitsync.reporting.domain;

import java.util.List;

/** Port: a client's weigh-ins (Body Metrics). */
public interface WeightLog {

    /** The weigh-ins on the days of {@code period}, the oldest first. */
    List<WeighIn> weighInsIn(UserId client, Period period);
}
