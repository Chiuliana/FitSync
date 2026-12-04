package com.fitsync.social.infrastructure;

import com.fitsync.social.domain.Block;
import com.fitsync.social.domain.BlockRepository;
import com.fitsync.social.domain.UserId;
import java.sql.Timestamp;
import java.util.List;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

/** Adapter: blocks in {@code social.user_block}, one row per blocker and blocked person. */
@Component
class JdbcBlockRepository implements BlockRepository {

    private final JdbcClient jdbc;

    JdbcBlockRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public void save(Block block) {
        jdbc.sql("""
                        INSERT INTO social.user_block (blocker_id, blocked_id, blocked_at) VALUES (?, ?, ?)
                        ON CONFLICT (blocker_id, blocked_id) DO NOTHING""")
                .params(block.blocker().value(), block.blocked().value(), Timestamp.from(block.blockedAt()))
                .update();
    }

    @Override
    public boolean delete(UserId blocker, UserId blocked) {
        return jdbc.sql("DELETE FROM social.user_block WHERE blocker_id = ? AND blocked_id = ?")
                .params(blocker.value(), blocked.value())
                .update() > 0;
    }

    @Override
    public boolean eitherWay(UserId one, UserId other) {
        return jdbc.sql("""
                        SELECT count(*) FROM social.user_block
                        WHERE (blocker_id = ? AND blocked_id = ?) OR (blocker_id = ? AND blocked_id = ?)""")
                .params(one.value(), other.value(), other.value(), one.value())
                .query(Long.class).single() > 0;
    }

    @Override
    public List<Block> findByBlocker(UserId blocker) {
        return jdbc.sql("SELECT blocker_id, blocked_id, blocked_at FROM social.user_block WHERE blocker_id = ?"
                        + " ORDER BY blocked_at DESC")
                .param(blocker.value())
                .query((row, number) -> new Block(new UserId(row.getObject("blocker_id", UUID.class)),
                        new UserId(row.getObject("blocked_id", UUID.class)), row.getTimestamp("blocked_at").toInstant()))
                .list();
    }
}
