package com.fitsync.notification.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.lang.System.Logger;
import java.lang.System.Logger.Level;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.ResourceBundle;
import java.util.UUID;
import java.util.function.Supplier;
import org.junit.jupiter.api.Test;

/**
 * <b>Decorator</b> (FR-24): logging, retries and a rate limit are added around a sender without changing it, each
 * decorator doing one thing, and they stack.
 */
class SenderDecoratorsTest {

    private static final UserId ANA = new UserId(UUID.randomUUID());
    private static final UserId DAN = new UserId(UUID.randomUUID());

    /** The sender being decorated: fails a given number of times, then sends; records every try. */
    private static final class FlakySender implements NotificationSender {
        final List<Message> tries = new ArrayList<>();
        int failuresLeft;

        FlakySender(int failures) {
            this.failuresLeft = failures;
        }

        @Override
        public Delivery send(Message message) {
            tries.add(message);
            if (failuresLeft > 0) {
                failuresLeft--;
                throw new DeliveryFailedException("mail server down", null);
            }
            return Delivery.SENT;
        }
    }

    @Test
    void retryTriesAgainAfterAFailureWaitingLongerEachTime() {
        var sender = new FlakySender(2);
        List<Duration> waits = new ArrayList<>();
        var retry = new RetrySenderDecorator(sender, 3, Duration.ofMillis(200), waits::add);

        assertThat(retry.send(message(ANA))).isEqualTo(Delivery.SENT);

        assertThat(sender.tries).hasSize(3);
        assertThat(waits).containsExactly(Duration.ofMillis(200), Duration.ofMillis(400));
    }

    @Test
    void retryGivesUpAfterTheLastTry() {
        var sender = new FlakySender(5);
        var retry = new RetrySenderDecorator(sender, 3, Duration.ZERO, duration -> { });

        assertThatThrownBy(() -> retry.send(message(ANA))).isInstanceOf(DeliveryFailedException.class);
        assertThat(sender.tries).hasSize(3);
        assertThatIllegalArgumentException().isThrownBy(() -> new RetrySenderDecorator(sender, 0, Duration.ZERO,
                duration -> { }));
    }

    @Test
    void theRateLimitCountsPerPersonInAMovingWindow() {
        var sender = new FlakySender(0);
        var clock = new MovableClock(Instant.parse("2026-12-22T10:00:00Z"));
        var limited = new RateLimitSenderDecorator(sender, 2, Duration.ofHours(1), clock);

        assertThat(limited.send(message(ANA))).isEqualTo(Delivery.SENT);
        clock.move(Duration.ofMinutes(30));
        assertThat(limited.send(message(ANA))).isEqualTo(Delivery.SENT);
        assertThat(limited.send(message(ANA))).isEqualTo(Delivery.RATE_LIMITED);    // third within the hour
        assertThat(limited.send(message(DAN))).isEqualTo(Delivery.SENT);            // Dan has his own count

        clock.move(Duration.ofMinutes(30));                                          // the first one is an hour old
        assertThat(limited.send(message(ANA))).isEqualTo(Delivery.SENT);

        assertThat(sender.tries).extracting(Message::recipient).containsExactly(ANA, ANA, DAN, ANA);
    }

    @Test
    void loggingPassesTheMessageOnAndLogsTheOutcome() {
        var log = new RecordingLogger();
        var logging = new LoggingSenderDecorator(new FlakySender(0), Channel.EMAIL, log);

        assertThat(logging.send(message(ANA))).isEqualTo(Delivery.SENT);
        assertThat(log.lines).singleElement().asString().startsWith("INFO").contains("EMAIL").contains("SENT");

        var failing = new LoggingSenderDecorator(new FlakySender(1), Channel.EMAIL, log);
        assertThatThrownBy(() -> failing.send(message(ANA))).isInstanceOf(DeliveryFailedException.class);
        assertThat(log.lines.getLast()).startsWith("WARNING").contains("failed");
    }

    @Test
    void theDecoratorsStackAroundTheSameSender() {
        var sender = new FlakySender(1);                                          // fails once, then works
        var log = new RecordingLogger();
        var clock = new MovableClock(Instant.parse("2026-12-22T10:00:00Z"));
        NotificationSender stack = new LoggingSenderDecorator(
                new RateLimitSenderDecorator(
                        new RetrySenderDecorator(sender, 3, Duration.ZERO, duration -> { }),
                        1, Duration.ofHours(1), clock),
                Channel.EMAIL, log);

        assertThat(stack.send(message(ANA))).isEqualTo(Delivery.SENT);             // retried under the hood
        assertThat(stack.send(message(ANA))).isEqualTo(Delivery.RATE_LIMITED);     // never reaches the sender

        assertThat(sender.tries).hasSize(2);
        assertThat(log.lines).hasSize(2);
        assertThat(log.lines.getLast()).contains("RATE_LIMITED");
    }

    private static Message message(UserId to) {
        return new Message(NotificationId.newId(), to, "someone@example.com", NotificationType.PERSONAL_RECORD,
                "New personal record", "You lifted 85 kg.");
    }

    private static final class MovableClock extends Clock {
        private Instant now;

        MovableClock(Instant now) {
            this.now = now;
        }

        void move(Duration by) {
            now = now.plus(by);
        }

        @Override
        public ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return this;
        }

        @Override
        public Instant instant() {
            return now;
        }
    }

    /** Keeps each log line as "LEVEL text", with the {0}-style parameters filled in. */
    private static final class RecordingLogger implements Logger {
        final List<String> lines = new ArrayList<>();

        @Override
        public String getName() {
            return "test";
        }

        @Override
        public boolean isLoggable(Level level) {
            return true;
        }

        @Override
        public void log(Level level, ResourceBundle bundle, String msg, Throwable thrown) {
            lines.add(level + " " + msg);
        }

        @Override
        public void log(Level level, ResourceBundle bundle, String format, Object... params) {
            lines.add(level + " " + java.text.MessageFormat.format(format, params));
        }

        @Override
        public void log(Level level, Supplier<String> msgSupplier) {
            lines.add(level + " " + msgSupplier.get());
        }
    }
}
