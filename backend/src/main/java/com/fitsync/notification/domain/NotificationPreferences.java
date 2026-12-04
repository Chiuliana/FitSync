package com.fitsync.notification.domain;

import java.util.EnumSet;
import java.util.HashSet;
import java.util.Objects;
import java.util.Set;

/**
 * A user's notification preferences (FR-25): for each type of notification and each channel, on or off.
 * <p>
 * Everything is on until the user turns it off, so only the switches that are off are kept: a new user, and every
 * new type or channel, gets notifications without anything stored.
 */
public final class NotificationPreferences {

    /** One switch: a type of notification on one channel. */
    public record Switch(NotificationType type, Channel channel) {

        public Switch {
            Objects.requireNonNull(type, "type must not be null");
            Objects.requireNonNull(channel, "channel must not be null");
        }
    }

    private final UserId userId;
    private final Set<Switch> off;

    private NotificationPreferences(UserId userId, Set<Switch> off) {
        this.userId = Objects.requireNonNull(userId, "userId must not be null");
        this.off = new HashSet<>(off);
    }

    /** Everything on: a user who never changed a switch. */
    public static NotificationPreferences allOn(UserId userId) {
        return new NotificationPreferences(userId, Set.of());
    }

    public static NotificationPreferences reconstitute(UserId userId, Set<Switch> off) {
        return new NotificationPreferences(userId, off);
    }

    public boolean isOn(NotificationType type, Channel channel) {
        return !off.contains(new Switch(type, channel));
    }

    public void set(NotificationType type, Channel channel, boolean on) {
        var key = new Switch(type, channel);
        if (on) {
            off.remove(key);
        } else {
            off.add(key);
        }
    }

    /** The channels a notification of this type goes to. */
    public Set<Channel> channelsFor(NotificationType type) {
        var channels = EnumSet.noneOf(Channel.class);
        for (var channel : Channel.values()) {
            if (isOn(type, channel)) {
                channels.add(channel);
            }
        }
        return channels;
    }

    public UserId userId() {
        return userId;
    }

    /** The switches that are off. */
    public Set<Switch> off() {
        return Set.copyOf(off);
    }
}
