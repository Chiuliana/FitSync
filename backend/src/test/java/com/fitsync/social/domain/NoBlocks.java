package com.fitsync.social.domain;

import java.util.List;

/** A block repository with no blocks, for tests that are not about blocking (FR-19). */
public final class NoBlocks implements BlockRepository {

    public static final NoBlocks INSTANCE = new NoBlocks();

    private NoBlocks() {
    }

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
}
