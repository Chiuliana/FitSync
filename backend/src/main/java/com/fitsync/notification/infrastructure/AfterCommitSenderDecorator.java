package com.fitsync.notification.infrastructure;

import com.fitsync.notification.domain.Delivery;
import com.fitsync.notification.domain.Message;
import com.fitsync.notification.domain.NotificationSender;
import com.fitsync.notification.domain.SenderDecorator;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/**
 * <b>Decorator – a Concrete Decorator</b> (infrastructure, because it needs Spring's transactions). An email is sent
 * only <b>after</b> the transaction that caused it has committed: a workout completed, a plan assigned. If that
 * transaction rolls back, no email about it goes out; and a mail server that is down can never undo the workout,
 * because by then it is saved. A failure after the commit is logged, not thrown: the user's request has already
 * succeeded. Outside a transaction (a plain unit test) the email is sent at once.
 */
final class AfterCommitSenderDecorator extends SenderDecorator {

    private static final Logger log = LoggerFactory.getLogger(AfterCommitSenderDecorator.class);

    AfterCommitSenderDecorator(NotificationSender wrapped) {
        super(wrapped);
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
                    wrapped.send(message);
                } catch (RuntimeException failure) {
                    log.warn("Email for notification {} was not sent: {}", message.id(), failure.getMessage());
                }
            }
        });
        return Delivery.SENT;                                                    // handed over; sent after the commit
    }
}
