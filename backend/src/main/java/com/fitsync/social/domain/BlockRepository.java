package com.fitsync.social.domain;

import java.util.List;

/** Port: who blocked whom (FR-19). */
public interface BlockRepository {

    /** Nobody blocked anybody: for the places that do not care, such as a few tests. */
    BlockRepository NONE = new BlockRepository() {
        @Override
        public void save(Block block) {
            throw new UnsupportedOperationException();
        }

        @Override
        public boolean delete(UserId blocker, UserId blocked) {
            return false;
        }

        @Override
        public boolean eitherWay(UserId one, UserId other) {
            return false;
        }

        @Override
        public List<Block> findByBlocker(UserId blocker) {
            return List.of();
        }
    };

    /** Saves the block; blocking the same person again changes nothing. */
    void save(Block block);

    /** @return whether there was such a block */
    boolean delete(UserId blocker, UserId blocked);

    /** Whether one of the two blocked the other. */
    boolean eitherWay(UserId one, UserId other);

    /** The people this user blocked, the latest first. */
    List<Block> findByBlocker(UserId blocker);
}
