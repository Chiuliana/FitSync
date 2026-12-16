package com.fitsync.notification.infrastructure;

import com.fitsync.notification.application.GetNotificationsHandler;
import com.fitsync.notification.application.GetNotificationPreferencesHandler;
import com.fitsync.notification.application.InAppSenderCreator;
import com.fitsync.notification.application.UpdateNotificationPreferencesHandler;
import com.fitsync.notification.application.MarkNotificationReadHandler;
import com.fitsync.notification.application.NotifyHandler;
import com.fitsync.notification.domain.NotificationPreferenceRepository;
import com.fitsync.notification.domain.NotificationRepository;
import com.fitsync.notification.domain.NotificationSenderCreator;
import com.fitsync.notification.domain.Recipients;
import com.fitsync.notification.domain.RetrySenderDecorator;
import java.time.Clock;
import java.util.List;
import java.util.concurrent.Executor;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.mail.MailSender;

/**
 * Wires the Notification use cases (FR-24). The two channels are the two Factory Method creators; {@code NotifyHandler}
 * gets both and never knows which sender each one makes.
 */
@Configuration
@EnableConfigurationProperties(NotificationProperties.class)
class NotificationConfiguration {

    @Bean
    InAppSenderCreator inAppSenderCreator(NotificationRepository notifications, Clock clock) {
        return new InAppSenderCreator(notifications, clock);
    }

    /** Emails leave on Spring Boot's background threads ({@code spring.task.execution} in application.yml). */
    @Bean
    EmailSenderCreator emailSenderCreator(MailSender mail, NotificationProperties properties, Clock clock,
                                          @Qualifier("applicationTaskExecutor") Executor background) {
        return new EmailSenderCreator(mail, properties, clock, RetrySenderDecorator.Pause.THREAD_SLEEP, background);
    }

    /** In the app first: it is saved with the event; the email follows after the commit, in the background. */
    @Bean
    NotifyHandler notifyHandler(InAppSenderCreator inApp, EmailSenderCreator email, Recipients recipients,
                                NotificationPreferenceRepository preferences) {
        return new NotifyHandler(List.<NotificationSenderCreator>of(inApp, email), recipients, preferences);
    }

    @Bean
    GetNotificationPreferencesHandler getNotificationPreferencesHandler(NotificationPreferenceRepository preferences) {
        return new GetNotificationPreferencesHandler(preferences);
    }

    @Bean
    UpdateNotificationPreferencesHandler updateNotificationPreferencesHandler(
            NotificationPreferenceRepository preferences) {
        return new UpdateNotificationPreferencesHandler(preferences);
    }

    @Bean
    GetNotificationsHandler getNotificationsHandler(NotificationRepository notifications) {
        return new GetNotificationsHandler(notifications);
    }

    @Bean
    MarkNotificationReadHandler markNotificationReadHandler(NotificationRepository notifications, Clock clock) {
        return new MarkNotificationReadHandler(notifications, clock);
    }
}
