package com.fitsync.notification.infrastructure;

import com.fitsync.notification.domain.Delivery;
import com.fitsync.notification.domain.Message;
import com.fitsync.notification.domain.NotificationSender;
import com.fitsync.notification.domain.SenderDecorator;
import java.util.concurrent.Executor;
import java.util.concurrent.RejectedExecutionException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/**
 * <b>Decorator – a Concrete Decorator</b> (infrastructure, because it needs Spring's transactions). An email is sent
 * only <b>after</b> the transaction that caused it has committed (a workout completed, a plan assigned), and <b>in
 * the background</b>. If that transaction rolls back, no email about it goes out; a mail server that is down can never
 * undo the workout, because by then it is saved; and one that is slow keeps no user waiting, because another thread
 * talks to it. The answer is therefore {@link Delivery#QUEUED}: what became of the email is known later and is logged.
 * A failure is logged too, not thrown: the user's request has already succeeded. Outside a transaction (a plain unit
 * test) the email is sent at once.
 */
final class AfterCommitSenderDecorator extends SenderDecorator {

    private static final Logger log = LoggerFactory.getLogger(AfterCommitSenderDecorator.class);

    private final Executor background;

    AfterCommitSenderDecorator(NotificationSender wrapped, Executor background) {
        super(wrapped);
        this.background = background;
    }

    @Override
    public Delivery send(Message message) {
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            return super.send(message);
        }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                try {
                    background.execute(() -> sendNow(message));
                } catch (RejectedExecutionException full) {
                    log.warn("Email for notification {} was not sent: too many are waiting", message.id());
                }
            }
        });
        return Delivery.QUEUED;
    }

    private void sendNow(Message message) {
        try {
            wrapped.send(message);
        } catch (RuntimeException failure) {
            log.warn("Email for notification {} was not sent: {}", message.id(), failure.getMessage());
        }
    }
}
