package com.fitsync.notification.domain;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;

/**
 * <b>Decorator – a Concrete Decorator.</b> Lets through at most {@code limit} messages per person in any
 * {@code window} (e.g. 10 emails an hour), so a burst of events (five exercises, five suggestions) does not flood an
 * inbox (FR-24). A message over the limit is not passed on and comes back as {@link Delivery#RATE_LIMITED}; the
 * notification is still in the app. Time comes from the {@link Clock}, so a test can move it.
 * <p>
 * The counts are kept in memory: enough for one application instance (Phase 1).
 */
public final class RateLimitSenderDecorator extends SenderDecorator {

    private final int limit;
    private final Duration window;
    private final Clock clock;
    private final Map<UserId, Deque<Instant>> sentTimes = new ConcurrentHashMap<>();

    public RateLimitSenderDecorator(NotificationSender wrapped, int limit, Duration window, Clock clock) {
        super(wrapped);
        if (limit < 1) {
            throw new IllegalArgumentException("limit must be at least 1");
        }
        this.limit = limit;
        this.window = Objects.requireNonNull(window, "window must not be null");
        this.clock = Objects.requireNonNull(clock, "clock must not be null");
    }

    @Override
    public Delivery send(Message message) {
        var now = clock.instant();
        var times = sentTimes.computeIfAbsent(message.recipient(), user -> new ArrayDeque<>());
        synchronized (times) {
            while (!times.isEmpty() && !times.peekFirst().isAfter(now.minus(window))) {
                times.pollFirst();                                             // older than the window
            }
            if (times.size() >= limit) {
                return Delivery.RATE_LIMITED;
            }
            times.addLast(now);
        }
        return super.send(message);
    }
}
