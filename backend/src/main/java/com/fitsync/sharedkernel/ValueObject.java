package com.fitsync.sharedkernel;

/**
 * Marker for value objects: small immutable objects defined only by their values, with no identity
 * (e.g. {@code Weight(2.5 kg)}, {@code Reps(8)}, {@code WorkoutSessionId}).
 * <p>
 * Implement value objects as Java {@code record}s: records are immutable and already compare by value.
 * Validate in the compact constructor so an invalid value can never exist.
 */
public interface ValueObject {
}
