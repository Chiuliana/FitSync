package com.fitsync.notification.application;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitsync.notification.domain.Channel;
import com.fitsync.notification.domain.Delivery;
import com.fitsync.notification.domain.Message;
import com.fitsync.notification.domain.Notification;
import com.fitsync.notification.domain.NotificationErrors;
import com.fitsync.notification.domain.NotificationId;
import com.fitsync.notification.domain.NotificationRepository;
import com.fitsync.notification.domain.NotificationSender;
import com.fitsync.notification.domain.NotificationSenderCreator;
import com.fitsync.notification.domain.NotificationType;
import com.fitsync.notification.domain.UserId;
import com.fitsync.sharedkernel.Result;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import com.fitsync.notification.domain.NotificationErrors;
import com.fitsync.notification.domain.NotificationPreferenceRepository;
import com.fitsync.notification.domain.NotificationPreferences;
import com.fitsync.notification.domain.UserId;
import com.fitsync.sharedkernel.Result;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/** FR-24: notifying on every channel, listing, and marking read. */
class NotificationHandlersTest {

    private static final UUID ANA = UUID.randomUUID();
    private static final UUID DAN = UUID.randomUUID();
    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-12-22T18:00:00Z"), ZoneOffset.UTC);

    private final InMemoryNotifications store = new InMemoryNotifications();
    private final List<Message> emailed = new ArrayList<>();
    private final NotificationSenderCreator email = new NotificationSenderCreator() {
        @Override
        protected NotificationSender createSender() {
            return message -> {
                emailed.add(message);
                return Delivery.SENT;
            };
        }

        @Override
        public Channel channel() {
            return Channel.EMAIL;
        }
    };
    private final InMemoryPreferences preferences = new InMemoryPreferences();
    private final NotifyHandler notify = new NotifyHandler(List.of(new InAppSenderCreator(store, CLOCK), email),
            user -> user.value().equals(ANA) ? Optional.of("ana@example.com") : Optional.empty(), preferences);
    private final GetNotificationPreferencesHandler getPreferences = new GetNotificationPreferencesHandler(preferences);
    private final UpdateNotificationPreferencesHandler updatePreferences =
            new UpdateNotificationPreferencesHandler(preferences);

    /** Keeps preferences in memory, as the JDBC adapter does in the database. */
    static final class InMemoryPreferences implements NotificationPreferenceRepository {
        private final Map<UserId, Set<NotificationPreferences.Switch>> off = new HashMap<>();

        @Override
        public NotificationPreferences findFor(UserId userId) {
            return NotificationPreferences.reconstitute(userId, off.getOrDefault(userId, Set.of()));
        }

        @Override
        public void save(NotificationPreferences preferences) {
            off.put(preferences.userId(), preferences.off());
        }
    }
    private final GetNotificationsHandler list = new GetNotificationsHandler(store);
    private final MarkNotificationReadHandler markRead = new MarkNotificationReadHandler(store, CLOCK);

    @Test
    void oneNotificationGoesToEveryChannel() {
        var id = notify.handle(new NotifyCommand(ANA, NotificationType.NEW_PLAN, "New plan", "Starts Monday."));

        assertThat(list.handle(ANA)).singleElement().satisfies(view -> {
            assertThat(view.id()).isEqualTo(id);
            assertThat(view.type()).isEqualTo("NEW_PLAN");
            assertThat(view.title()).isEqualTo("New plan");
            assertThat(view.body()).isEqualTo("Starts Monday.");
            assertThat(view.createdAt()).isEqualTo(CLOCK.instant());
            assertThat(view.read()).isFalse();
        });
        assertThat(emailed).singleElement().satisfies(message -> {
            assertThat(message.id().value()).isEqualTo(id);                     // the same notification
            assertThat(message.emailAddress()).hasValue("ana@example.com");
        });
        assertThat(notify.commandType()).isEqualTo(NotifyCommand.class);
    }

    @Test
    void withoutAKnownEmailTheMessageHasNoAddress() {
        notify.handle(new NotifyCommand(DAN, NotificationType.NEW_PLAN, "New plan", "Starts Monday."));

        assertThat(emailed).singleElement().satisfies(message -> assertThat(message.emailAddress()).isEmpty());
        assertThat(list.handle(DAN)).hasSize(1);                                  // still in the app
    }

    @Test
    void theRecipientMarksTheirNotificationRead() {
        var id = notify.handle(new NotifyCommand(ANA, NotificationType.NEW_PLAN, "New plan", "Starts Monday."));

        assertThat(markRead.handle(new MarkNotificationReadCommand(DAN, id)))
                .isEqualTo(Result.failure(NotificationErrors.NOTIFICATION_NOT_FOUND));
        assertThat(markRead.handle(new MarkNotificationReadCommand(ANA, UUID.randomUUID())))
                .isEqualTo(Result.failure(NotificationErrors.NOTIFICATION_NOT_FOUND));
        assertThat(markRead.handle(new MarkNotificationReadCommand(ANA, id)).orElseThrow().read()).isTrue();
        assertThat(list.handle(ANA).getFirst().read()).isTrue();
        assertThat(markRead.commandType()).isEqualTo(MarkNotificationReadCommand.class);
    }

    @Test
    void eachUserSeesOnlyTheirOwn() {
        notify.handle(new NotifyCommand(ANA, NotificationType.NEW_PLAN, "New plan", "Starts Monday."));

        assertThat(list.handle(DAN)).isEmpty();
    }

    private static final class InMemoryNotifications implements NotificationRepository {
        final Map<NotificationId, Notification> saved = new LinkedHashMap<>();

        @Override
        public void save(Notification notification) {
            saved.put(notification.id(), notification);
        }

        @Override
        public Optional<Notification> findById(NotificationId id) {
            return Optional.ofNullable(saved.get(id));
        }

        @Override
        public List<Notification> findLatestFor(UserId recipient, int limit) {
            return saved.values().stream().filter(n -> n.recipientId().equals(recipient))
                    .sorted(Comparator.comparing(Notification::createdAt).reversed()).limit(limit).toList();
        }
    }
    @Test
    void everyPreferenceStartsOn() {
        assertThat(getPreferences.handle(ANA).preferences()).hasSize(NotificationType.values().length)
                .allSatisfy((type, channels) -> assertThat(channels).containsOnly(
                        Map.entry("IN_APP", true), Map.entry("EMAIL", true)));
    }

    @Test
    void aSwitchedOffChannelIsSkippedAndTheOthersStillDeliver() {
        var result = updatePreferences.handle(new UpdateNotificationPreferencesCommand(ANA,
                Map.of("NEW_PLAN", Map.of("EMAIL", false))));
        assertThat(result).isInstanceOf(Result.Success.class);

        notify.handle(new NotifyCommand(ANA, NotificationType.NEW_PLAN, "New plan", "Starts Monday."));
        notify.handle(new NotifyCommand(ANA, NotificationType.PERSONAL_RECORD, "Record", "100 kg."));

        assertThat(list.handle(ANA)).hasSize(2);                                // in the app: both
        assertThat(emailed).singleElement()                                     // by email: only the record
                .satisfies(message -> assertThat(message.type()).isEqualTo(NotificationType.PERSONAL_RECORD));
        assertThat(getPreferences.handle(ANA).preferences().get("NEW_PLAN"))
                .containsEntry("EMAIL", false).containsEntry("IN_APP", true);
    }

    @Test
    void anUnknownNameChangesNothing() {
        var result = updatePreferences.handle(new UpdateNotificationPreferencesCommand(ANA,
                Map.of("NEW_PLAN", Map.of("EMAIL", false), "BIRTHDAY", Map.of("EMAIL", false))));

        assertThat(result).isEqualTo(Result.failure(NotificationErrors.PREFERENCE_UNKNOWN));
        assertThat(getPreferences.handle(ANA).preferences().get("NEW_PLAN")).containsEntry("EMAIL", true);
    }
}
