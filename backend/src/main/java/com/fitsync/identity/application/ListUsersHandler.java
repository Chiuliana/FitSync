package com.fitsync.identity.application;

import com.fitsync.identity.domain.UserRepository;
import java.util.List;

/** The administrator's list of every account, the newest first (FR-29). */
public final class ListUsersHandler {

    private final UserRepository users;

    public ListUsersHandler(UserRepository users) {
        this.users = users;
    }

    public List<AdminUserView> handle() {
        return users.findAll().stream().map(AdminUserView::of).toList();
    }
}
