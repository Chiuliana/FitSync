package com.fitsync.social.domain;

import java.util.List;

/** Port: who blocked whom (FR-19). */
public interface BlockRepository {

    /** Saves the block; blocking the same person again changes nothing. */
    void save(Block block);

    /** @return whether there was such a block */
    boolean delete(UserId blocker, UserId blocked);

    /** Whether one of the two blocked the other. */
    boolean eitherWay(UserId one, UserId other);

    /** The people this user blocked, the latest first. */
    List<Block> findByBlocker(UserId blocker);
}
