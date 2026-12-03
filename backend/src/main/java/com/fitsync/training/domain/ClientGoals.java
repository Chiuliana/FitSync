package com.fitsync.training.domain;

/**
 * Port: the client's goal (FR-03), which chooses their {@link GoalProfileFactory}. Implemented in Training's
 * {@code infrastructure} by an adapter that asks {@code identity.contracts.Profiles}, so the domain never sees
 * Identity.
 */
public interface ClientGoals {

    /** The client's goal, or {@link Goal#DEFAULT} when they have not chosen one. */
    Goal goalOf(ClientId client);
}
