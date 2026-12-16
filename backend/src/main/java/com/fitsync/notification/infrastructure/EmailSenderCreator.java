package com.fitsync.notification.infrastructure;

import com.fitsync.notification.domain.Channel;
import com.fitsync.notification.domain.LoggingSenderDecorator;
import com.fitsync.notification.domain.NotificationSender;
import com.fitsync.notification.domain.NotificationSenderCreator;
import com.fitsync.notification.domain.RateLimitSenderDecorator;
import com.fitsync.notification.domain.RetrySenderDecorator;
import java.time.Clock;
import java.time.Duration;
import java.util.concurrent.Executor;
import org.springframework.mail.MailSender;

/**
 * <b>Factory Method – a Concrete Creator.</b> The email channel: its factory method makes an {@link SmtpEmailSender}
 * and wraps it in the decorators email needs (Decorator pattern), from the outside in:
 * <pre>
 *   AfterCommit → Logging → RateLimit → Retry → SmtpEmailSender
 * </pre>
 * The email waits for the commit and leaves in the background; the outcome is logged once; a message over the limit is dropped before any try; a
 * failed try is repeated. Changing the stack changes only this method, never the sender.
 */
final class EmailSenderCreator extends NotificationSenderCreator {

    private final MailSender mail;
    private final NotificationProperties properties;
    private final Clock clock;
    private final RetrySenderDecorator.Pause pause;
    private final Executor background;

    EmailSenderCreator(MailSender mail, NotificationProperties properties, Clock clock,
                       RetrySenderDecorator.Pause pause, Executor background) {
        this.mail = mail;
        this.properties = properties;
        this.clock = clock;
        this.pause = pause;
        this.background = background;
    }

    @Override
    protected NotificationSender createSender() {
        NotificationSender sender = new SmtpEmailSender(mail, properties.from());
        sender = new RetrySenderDecorator(sender, properties.retryAttempts(), properties.retryBackoff(), pause);
        sender = new RateLimitSenderDecorator(sender, properties.rateLimitPerHour(), Duration.ofHours(1), clock);
        sender = new LoggingSenderDecorator(sender, Channel.EMAIL);
        return new AfterCommitSenderDecorator(sender, background);
    }

    @Override
    public Channel channel() {
        return Channel.EMAIL;
    }
}
