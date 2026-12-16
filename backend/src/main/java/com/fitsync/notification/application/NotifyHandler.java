package com.fitsync.notification.application;

import com.fitsync.notification.domain.Message;
import com.fitsync.notification.domain.NotificationId;
import com.fitsync.notification.domain.NotificationPreferenceRepository;
import com.fitsync.notification.domain.NotificationSenderCreator;
import com.fitsync.notification.domain.Recipients;
import com.fitsync.notification.domain.UserId;
import com.fitsync.sharedkernel.CommandHandler;
import java.util.List;
import java.util.UUID;

/**
 * FR-24: delivers one notification on every channel. <b>Factory Method – the client:</b> it holds a list of
 * {@link NotificationSenderCreator}s and calls {@code deliver} on each, never knowing which sender a channel uses, so
 * adding a channel does not change this class. Only the channels the user left on for this type are used (FR-25).
 */
public final class NotifyHandler implements CommandHandler<NotifyCommand, UUID> {

    private final List<NotificationSenderCreator> channels;
    private final Recipients recipients;
    private final NotificationPreferenceRepository preferences;

    public NotifyHandler(List<NotificationSenderCreator> channels, Recipients recipients,
                         NotificationPreferenceRepository preferences) {
        this.channels = List.copyOf(channels);
        this.recipients = recipients;
        this.preferences = preferences;
    }

    @Override
    public Class<NotifyCommand> commandType() {
        return NotifyCommand.class;
    }

    @Override
    public UUID handle(NotifyCommand command) {
        var recipient = new UserId(command.userId());
        var message = new Message(NotificationId.newId(), recipient, recipients.emailOf(recipient).orElse(null),
                command.type(), command.title(), command.body(),
                command.mentionedUserId() == null ? null : new UserId(command.mentionedUserId()));
        var wanted = preferences.findFor(recipient).channelsFor(command.type());
        for (NotificationSenderCreator channel : channels) {
            if (wanted.contains(channel.channel())) {
                channel.deliver(message);
            }
        }
        return message.id().value();
    }
}
