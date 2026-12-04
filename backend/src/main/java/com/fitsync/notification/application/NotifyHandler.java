package com.fitsync.notification.application;

import com.fitsync.notification.domain.Message;
import com.fitsync.notification.domain.NotificationId;
import com.fitsync.notification.domain.NotificationSenderCreator;
import com.fitsync.notification.domain.Recipients;
import com.fitsync.notification.domain.UserId;
import com.fitsync.sharedkernel.CommandHandler;
import java.util.List;
import java.util.UUID;

/**
 * FR-24: delivers one notification on every channel. <b>Factory Method – the client:</b> it holds a list of
 * {@link NotificationSenderCreator}s and calls {@code deliver} on each, never knowing which sender a channel uses, so
 * adding a channel does not change this class. Every type goes to every channel in Phase 1 (preferences per type and
 * channel are FR-25, Phase 2).
 */
public final class NotifyHandler implements CommandHandler<NotifyCommand, UUID> {

    private final List<NotificationSenderCreator> channels;
    private final Recipients recipients;

    public NotifyHandler(List<NotificationSenderCreator> channels, Recipients recipients) {
        this.channels = List.copyOf(channels);
        this.recipients = recipients;
    }

    @Override
    public Class<NotifyCommand> commandType() {
        return NotifyCommand.class;
    }

    @Override
    public UUID handle(NotifyCommand command) {
        var recipient = new UserId(command.userId());
        var message = new Message(NotificationId.newId(), recipient, recipients.emailOf(recipient).orElse(null),
                command.type(), command.title(), command.body());
        for (NotificationSenderCreator channel : channels) {
            channel.deliver(message);
        }
        return message.id().value();
    }
}
