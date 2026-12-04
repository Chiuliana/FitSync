package com.fitsync.social.domain;

import java.util.Objects;

/**
 * One part of a client's progress as a viewer gets it (FR-20): either the data, or "hidden" when the client's privacy
 * settings do not let this viewer see it. Hidden is not the same as empty: a client with no workouts shares an empty
 * list, a client who keeps workouts private shares nothing.
 *
 * @param <T> the kind of data in this part
 */
public sealed interface ProgressPart<T> permits ProgressPart.Visible, ProgressPart.Hidden {

    /** The viewer may see the data. */
    record Visible<T>(T value) implements ProgressPart<T> {
        public Visible {
            Objects.requireNonNull(value, "value must not be null");
        }
    }

    /** The viewer may not see the data; it was not even read. */
    record Hidden<T>() implements ProgressPart<T> {
    }

    static <T> ProgressPart<T> visible(T value) {
        return new Visible<>(value);
    }

    static <T> ProgressPart<T> hidden() {
        return new Hidden<>();
    }
}
