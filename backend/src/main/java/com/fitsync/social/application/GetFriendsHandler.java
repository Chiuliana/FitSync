package com.fitsync.social.application;

import com.fitsync.social.domain.FriendshipRepository;
import com.fitsync.social.domain.UserDirectory;
import com.fitsync.social.domain.UserId;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

/** FR-19: the client's friends and the requests sent or received, the latest first; rejected ones are left out. */
public final class GetFriendsHandler {

    private final FriendshipRepository friendships;
    private final UserDirectory users;

    public GetFriendsHandler(FriendshipRepository friendships, UserDirectory users) {
        this.friendships = friendships;
        this.users = users;
    }

    public List<FriendshipView> handle(UUID userId) {
        var me = new UserId(userId);
        var live = friendships.findByUser(me).stream().filter(friendship -> friendship.status().isLive()).toList();
        if (live.isEmpty()) {
            return List.of();
        }
        var emails = users.emailsOf(live.stream().map(friendship -> friendship.otherThan(me).value())
                .collect(Collectors.toSet()));
        return live.stream()
                .map(friendship -> FriendshipView.of(friendship, me, emails.get(friendship.otherThan(me).value())))
                .toList();
    }
}
