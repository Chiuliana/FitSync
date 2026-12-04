package com.fitsync.identity.domain;

/** Whether an account may sign in (FR-29): an administrator can suspend it and reactivate it later. */
public enum AccountStatus {
    ACTIVE,
    SUSPENDED
}
