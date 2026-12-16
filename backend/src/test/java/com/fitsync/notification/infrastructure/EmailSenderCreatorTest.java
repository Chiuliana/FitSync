package com.fitsync.notification.infrastructure;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitsync.notification.domain.Channel;
import com.fitsync.notification.domain.Delivery;
import com.fitsync.notification.domain.Message;
import com.fitsync.notification.domain.NotificationId;
import com.fitsync.notification.domain.NotificationType;
import com.fitsync.notification.domain.UserId;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Executor;
import java.util.concurrent.RejectedExecutionException;
import org.junit.jupiter.api.Test;
import org.springframework.mail.MailSendException;
import org.springframework.mail.MailSender;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/**
 * The email channel's Factory Method builds the SMTP sender with its decorators: the email waits for the commit, a
 * failed try is repeated, and too many emails to one person are dropped.
 */
class EmailSenderCreatorTest {

    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-12-22T18:00:00Z"), ZoneOffset.UTC);
    private static final UserId ANA = new UserId(UUID.randomUUID());

    private final List<SimpleMailMessage> sent = new ArrayList<>();
    private int failuresLeft;
    private final MailSender mail = new MailSender() {
        @Override
        public void send(SimpleMailMessage message) {
            if (failuresLeft > 0) {
                failuresLeft--;
                throw new MailSendException("connection refused");
            }
            sent.add(message);
        }

        @Override
        public void send(SimpleMailMessage... messages) {
            for (SimpleMailMessage message : messages) {
                send(message);
            }
        }
    };
    private final List<Duration> waits = new ArrayList<>();
    private final EmailSenderCreator creator = new EmailSenderCreator(mail,
            new NotificationProperties("FitSync <noreply@fitsync.local>", 3, Duration.ofMillis(200), 2), CLOCK,
            waits::add, Runnable::run);

    @Test
    void sendsAPlainTextEmail() {
        assertThat(creator.deliver(message("ana@example.com"))).isEqualTo(Delivery.SENT);

        assertThat(sent).singleElement().satisfies(email -> {
            assertThat(email.getFrom()).isEqualTo("FitSync <noreply@fitsync.local>");
            assertThat(email.getTo()).containsExactly("ana@example.com");
            assertThat(email.getSubject()).isEqualTo("New personal record");
            assertThat(email.getText()).isEqualTo("You lifted 85 kg." + SmtpEmailSender.SIGNATURE);
        });
        assertThat(creator.channel()).isEqualTo(Channel.EMAIL);
    }

    @Test
    void aFailedTryIsRepeated() {
        failuresLeft = 2;

        assertThat(creator.deliver(message("ana@example.com"))).isEqualTo(Delivery.SENT);

        assertThat(sent).hasSize(1);
        assertThat(waits).containsExactly(Duration.ofMillis(200), Duration.ofMillis(400));
    }

    @Test
    void tooManyEmailsToOnePersonAreDropped() {
        creator.deliver(message("ana@example.com"));
        creator.deliver(message("ana@example.com"));

        assertThat(creator.deliver(message("ana@example.com"))).isEqualTo(Delivery.RATE_LIMITED);
        assertThat(sent).hasSize(2);
    }

    @Test
    void withoutAnAddressNothingIsSent() {
        assertThat(creator.deliver(message(null))).isEqualTo(Delivery.NO_ADDRESS);
        assertThat(sent).isEmpty();
    }

    @Test
    void insideATransactionTheEmailWaitsForTheCommit() {
        TransactionSynchronizationManager.initSynchronization();
        try {
            assertThat(creator.deliver(message("ana@example.com"))).isEqualTo(Delivery.QUEUED);
            assertThat(sent).isEmpty();                                           // not yet

            TransactionSynchronizationManager.getSynchronizations().forEach(TransactionSynchronization::afterCommit);
            assertThat(sent).hasSize(1);
        } finally {
            TransactionSynchronizationManager.clearSynchronization();
        }
    }

    @Test
    void aRolledBackTransactionSendsNothingAndAFailureAfterTheCommitIsOnlyLogged() {
        TransactionSynchronizationManager.initSynchronization();
        try {
            creator.deliver(message("ana@example.com"));
            TransactionSynchronizationManager.getSynchronizations()
                    .forEach(sync -> sync.afterCompletion(TransactionSynchronization.STATUS_ROLLED_BACK));
            assertThat(sent).isEmpty();                                           // afterCommit never ran
        } finally {
            TransactionSynchronizationManager.clearSynchronization();
        }

        TransactionSynchronizationManager.initSynchronization();
        try {
            failuresLeft = 10;                                                    // the mail server stays down
            creator.deliver(message("ana@example.com"));
            TransactionSynchronizationManager.getSynchronizations().forEach(TransactionSynchronization::afterCommit);
            assertThat(sent).isEmpty();                                           // no exception reached us
        } finally {
            TransactionSynchronizationManager.clearSynchronization();
        }
    }

    @Test
    void theEmailIsHandedToTheBackgroundAndAFullQueueIsOnlyLogged() {
        var background = new ArrayList<Runnable>();
        deliverAndCommit(creatorWith(background::add));
        assertThat(sent).isEmpty();                                               // the request is over, the email waits
        background.forEach(Runnable::run);
        assertThat(sent).hasSize(1);

        deliverAndCommit(creatorWith(_ -> {
            throw new RejectedExecutionException("queue full");
        }));
        assertThat(sent).hasSize(1);                                              // no exception reached us
    }

    private EmailSenderCreator creatorWith(Executor background) {
        return new EmailSenderCreator(mail, new NotificationProperties("FitSync <noreply@fitsync.local>", 3,
                Duration.ofMillis(200), 2), CLOCK, waits::add, background);
    }

    private static void deliverAndCommit(EmailSenderCreator creator) {
        TransactionSynchronizationManager.initSynchronization();
        try {
            creator.deliver(message("ana@example.com"));
            TransactionSynchronizationManager.getSynchronizations().forEach(TransactionSynchronization::afterCommit);
        } finally {
            TransactionSynchronizationManager.clearSynchronization();
        }
    }

    private static Message message(String email) {
        return new Message(NotificationId.newId(), ANA, email, NotificationType.PERSONAL_RECORD,
                "New personal record", "You lifted 85 kg.");
    }
}
