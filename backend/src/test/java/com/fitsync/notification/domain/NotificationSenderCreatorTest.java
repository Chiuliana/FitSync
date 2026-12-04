package com.fitsync.notification.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/**
 * <b>Factory Method</b> (FR-24): the creator delivers with whatever sender its factory method makes, so the caller
 * never knows the sender's class; the sender is made once and reused.
 */
class NotificationSenderCreatorTest {

    private static final Message MESSAGE = new Message(NotificationId.newId(), new UserId(UUID.randomUUID()),
            "ana@example.com", NotificationType.NEW_PLAN, "New plan", "Your coach assigned you a plan.");

    /** A concrete creator for the test: its factory method makes a recording sender and counts how often. */
    private static final class RecordingCreator extends NotificationSenderCreator {
        final List<Message> sent = new ArrayList<>();
        int created;

        @Override
        protected NotificationSender createSender() {
            created++;
            return message -> {
                sent.add(message);
                return Delivery.SENT;
            };
        }

        @Override
        public Channel channel() {
            return Channel.IN_APP;
        }
    }

    @Test
    void deliversWithTheSenderItsFactoryMethodMakes() {
        var creator = new RecordingCreator();

        assertThat(creator.deliver(MESSAGE)).isEqualTo(Delivery.SENT);

        assertThat(creator.sent).containsExactly(MESSAGE);
        assertThat(creator.channel()).isEqualTo(Channel.IN_APP);
    }

    @Test
    void theSenderIsMadeOnceAndReused() {
        var creator = new RecordingCreator();
        assertThat(creator.created).isZero();                                    // made only when first needed

        creator.deliver(MESSAGE);
        creator.deliver(MESSAGE);
        creator.deliver(MESSAGE);

        assertThat(creator.created).isEqualTo(1);
        assertThat(creator.sent).hasSize(3);
    }

    @Test
    void eachCreatorMakesItsOwnKindOfSender() {
        List<String> used = new ArrayList<>();
        NotificationSenderCreator inApp = creator(Channel.IN_APP, used);
        NotificationSenderCreator email = creator(Channel.EMAIL, used);

        for (NotificationSenderCreator channel : List.of(inApp, email)) {     // the caller treats them all alike
            channel.deliver(MESSAGE);
        }

        assertThat(used).containsExactly("IN_APP sender", "EMAIL sender");
    }

    private static NotificationSenderCreator creator(Channel channel, List<String> used) {
        return new NotificationSenderCreator() {
            @Override
            protected NotificationSender createSender() {
                return message -> {
                    used.add(channel + " sender");
                    return Delivery.SENT;
                };
            }

            @Override
            public Channel channel() {
                return channel;
            }
        };
    }
}
