package com.fitsync.social.domain;

/**
 * Who may see one kind of a client's data (FR-20). The levels widen the audience step by step, and each level keeps
 * everyone the level before it allowed:
 * <ul>
 *   <li>{@code PRIVATE}: only the client;</li>
 *   <li>{@code COACH}: the client and their coach;</li>
 *   <li>{@code FRIENDS}: the client, their coach and their friends;</li>
 *   <li>{@code PUBLIC}: every signed-in user.</li>
 * </ul>
 * The order of the constants is this order, from the smallest audience to the largest.
 */
public enum Visibility {
    PRIVATE,
    COACH,
    FRIENDS,
    PUBLIC;

    /** Whether someone with this relationship to the client may see data shared at this level. */
    public boolean allows(Relationship viewer) {
        return switch (viewer) {
            case SELF -> true;
            case COACH -> this != PRIVATE;
            case FRIEND -> this == FRIENDS || this == PUBLIC;
            case STRANGER -> this == PUBLIC;
        };
    }
}
