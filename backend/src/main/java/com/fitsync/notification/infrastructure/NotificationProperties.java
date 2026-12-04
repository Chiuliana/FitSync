package com.fitsync.notification.infrastructure;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * Settings for email notifications, read from {@code fitsync.notification.email.*} (FR-24). The mail server itself is
 * Spring's {@code spring.mail.*} (Mailpit in development).
 *
 * @param from             the sender shown in the email
 * @param retryAttempts    tries in all before giving up ({@code RetrySenderDecorator})
 * @param retryBackoff     the wait before the second try, doubled before each later one
 * @param rateLimitPerHour emails per user in any 60 minutes ({@code RateLimitSenderDecorator})
 */
@ConfigurationProperties("fitsync.notification.email")
record NotificationProperties(
        @DefaultValue("FitSync <noreply@fitsync.local>") String from,
        @DefaultValue("3") int retryAttempts,
        @DefaultValue("200ms") Duration retryBackoff,
        @DefaultValue("10") int rateLimitPerHour) {
}
