package com.fitsync.notification.domain;

import java.time.Duration;
import java.util.Objects;

/**
 * <b>Decorator – a Concrete Decorator.</b> Tries again when the wrapped sender fails, e.g. the mail server did not
 * answer for a moment (FR-24): up to {@code attempts} tries in all, waiting {@code backoff} before the second and twice
 * as long before each later one. If the last try fails, its failure is passed on.
 */
public final class RetrySenderDecorator extends SenderDecorator {

    /** Waits between tries; tests pass one that does not really wait. */
    @FunctionalInterface
    public interface Pause {
        void sleep(Duration duration);

        Pause THREAD_SLEEP = duration -> {
            try {
                Thread.sleep(duration);
            } catch (InterruptedException interrupted) {
                Thread.currentThread().interrupt();
                throw new DeliveryFailedException("Interrupted while waiting to try again", interrupted);
            }
        };
    }

    private final int attempts;
    private final Duration backoff;
    private final Pause pause;

    public RetrySenderDecorator(NotificationSender wrapped, int attempts, Duration backoff, Pause pause) {
        super(wrapped);
        if (attempts < 1) {
            throw new IllegalArgumentException("attempts must be at least 1");
        }
        this.attempts = attempts;
        this.backoff = Objects.requireNonNull(backoff, "backoff must not be null");
        this.pause = Objects.requireNonNull(pause, "pause must not be null");
    }

    @Override
    public Delivery send(Message message) {
        var wait = backoff;
        for (int attempt = 1; ; attempt++) {
            try {
                return super.send(message);
            } catch (DeliveryFailedException failure) {
                if (attempt == attempts) {
                    throw failure;
                }
                pause.sleep(wait);
                wait = wait.multipliedBy(2);
            }
        }
    }
}
