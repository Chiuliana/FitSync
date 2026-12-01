package com.fitsync.sharedkernel;

import java.util.Objects;
import java.util.function.Function;

/**
 * The outcome of an operation that can fail for an expected business reason:
 * either a {@link Success} with a value or a {@link Failure} with a {@link DomainError}.
 * <p>
 * Expected failures (invalid set, challenge already finished) are returned as values, so the caller
 * must handle them; exceptions are kept for real bugs and technical problems.
 * Because the interface is {@code sealed}, a {@code switch} over a result must cover both cases:
 * <pre>{@code
 * switch (result) {
 *     case Result.Success<SetId>(var id) -> ...
 *     case Result.Failure<SetId>(var error) -> ...
 * }
 * }</pre>
 *
 * @param <T> the type of the value on success
 */
public sealed interface Result<T> permits Result.Success, Result.Failure {

    record Success<T>(T value) implements Result<T> {
    }

    record Failure<T>(DomainError error) implements Result<T> {
        public Failure {
            Objects.requireNonNull(error, "error must not be null");
        }
    }

    static <T> Result<T> success(T value) {
        return new Success<>(value);
    }

    static <T> Result<T> failure(DomainError error) {
        return new Failure<>(error);
    }

    static <T> Result<T> failure(String code, String message) {
        return new Failure<>(new DomainError(code, message));
    }

    default boolean isSuccess() {
        return this instanceof Success<T>;
    }

    /** Transforms the value of a success; a failure is passed on unchanged. */
    default <U> Result<U> map(Function<? super T, ? extends U> mapper) {
        return switch (this) {
            case Success<T>(T value) -> success(mapper.apply(value));
            case Failure<T>(DomainError error) -> failure(error);
        };
    }
}
