package com.fitsync.metrics.domain;

import com.fitsync.sharedkernel.AggregateRoot;
import java.time.Instant;
import java.util.Objects;

/**
 * A client's weigh-in for one day (FR-14; specification, section 9: BodyWeight).
 * <p>
 * There is <b>one weigh-in per client and day</b>: weighing again the same day corrects the value instead of adding a
 * second one. The 7-day moving average (FR-15) needs one number per day, and "I typed 76.4, I meant 75.4" is the
 * common case. Logging and correcting both record {@link BodyWeightLogged}.
 */
public final class BodyWeight extends AggregateRoot<BodyWeightId> {

    private final ClientId ownerId;
    private final WeighInDate date;
    private Kilograms weight;
    private Instant loggedAt;

    private BodyWeight(BodyWeightId id, ClientId ownerId, WeighInDate date, Kilograms weight, Instant loggedAt) {
        super(id);
        this.ownerId = Objects.requireNonNull(ownerId, "ownerId must not be null");
        this.date = Objects.requireNonNull(date, "date must not be null");
        this.weight = Objects.requireNonNull(weight, "weight must not be null");
        this.loggedAt = Objects.requireNonNull(loggedAt, "loggedAt must not be null");
    }

    /** The first weigh-in of the day. */
    public static BodyWeight log(BodyWeightId id, ClientId owner, WeighInDate date, Kilograms weight, Instant now) {
        var weighIn = new BodyWeight(id, owner, date, weight, now);
        weighIn.registerEvent(new BodyWeightLogged(id, owner, date, weight, now));
        return weighIn;
    }

    /** A stored weigh-in; no event, nothing happened. */
    public static BodyWeight reconstitute(BodyWeightId id, ClientId owner, WeighInDate date, Kilograms weight,
                                          Instant loggedAt) {
        return new BodyWeight(id, owner, date, weight, loggedAt);
    }

    /** The same day weighed again: the new value replaces the old one. */
    public void correct(Kilograms newWeight, Instant now) {
        this.weight = Objects.requireNonNull(newWeight, "newWeight must not be null");
        this.loggedAt = Objects.requireNonNull(now, "now must not be null");
        registerEvent(new BodyWeightLogged(id(), ownerId, date, newWeight, now));
    }

    public ClientId ownerId() {
        return ownerId;
    }

    public WeighInDate date() {
        return date;
    }

    public Kilograms weight() {
        return weight;
    }

    public Instant loggedAt() {
        return loggedAt;
    }
}
