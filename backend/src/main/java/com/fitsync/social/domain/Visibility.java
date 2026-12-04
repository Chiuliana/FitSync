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
    PUBLIC
}
