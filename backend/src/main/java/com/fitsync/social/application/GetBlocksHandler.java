package com.fitsync.social.application;

import com.fitsync.social.domain.BlockRepository;
import com.fitsync.social.domain.UserDirectory;
import com.fitsync.social.domain.UserId;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

/** The people a user blocked, the latest first (FR-19). */
public final class GetBlocksHandler {

    private final BlockRepository blocks;
    private final UserDirectory users;

    public GetBlocksHandler(BlockRepository blocks, UserDirectory users) {
        this.blocks = blocks;
        this.users = users;
    }

    public List<BlockView> handle(UUID userId) {
        var found = blocks.findByBlocker(new UserId(userId));
        var emails = users.emailsOf(found.stream().map(block -> block.blocked().value()).collect(Collectors.toSet()));
        return found.stream()
                .map(block -> new BlockView(block.blocked().value(), emails.get(block.blocked().value()), block.blockedAt()))
                .toList();
    }

}
