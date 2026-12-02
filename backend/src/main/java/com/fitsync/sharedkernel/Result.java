package com.fitsync.sharedkernel;

import java.util.Arrays;
import java.util.Objects;
import java.util.Optional;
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

    /**
     * The error of the first failed result, in the order given; empty when all succeeded.
     * Validates several independent fields without nesting:
     * <pre>{@code
     * Optional<DomainError> problem = Result.firstFailure(height, goal);
     * if (problem.isPresent()) return Result.failure(problem.get());
     * }</pre>
     */
    static Optional<DomainError> firstFailure(Result<?>... results) {
        return Arrays.stream(results)
                .filter(result -> result instanceof Failure<?>)
                .map(result -> ((Failure<?>) result).error())
                .findFirst();
    }

    default boolean isSuccess() {
        return this instanceof Success<T>;
    }

    /**
     * The value of a success. Call it only where the result is known to be a success (e.g. after
     * {@link #firstFailure}); on a failure it throws, because reaching that point would be a bug.
     */
    default T orElseThrow() {
        return switch (this) {
            case Success<T>(T value) -> value;
            case Failure<T>(DomainError error) ->
                    throw new IllegalStateException("Expected a success but got " + error.code());
        };
    }

    /** Transforms the value of a success; a failure is passed on unchanged. */
    default <U> Result<U> map(Function<? super T, ? extends U> mapper) {
        return switch (this) {
            case Success<T>(T value) -> success(mapper.apply(value));
            case Failure<T>(DomainError error) -> failure(error);
        };
    }

    /**
     * Chains a next step that can itself fail: on success the step runs, on failure the chain stops
     * and the first error is passed on. Used to validate input step by step:
     * <pre>{@code
     * Email.parse(raw).flatMap(email -> Password.parse(rawPassword).flatMap(password -> register(email, password)))
     * }</pre>
     */
    default <U> Result<U> flatMap(Function<? super T, Result<U>> nextStep) {
        return switch (this) {
            case Success<T>(T value) -> nextStep.apply(value);
            case Failure<T>(DomainError error) -> failure(error);
        };
    }
}
