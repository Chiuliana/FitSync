package com.fitsync.coaching.infrastructure;

import com.fitsync.coaching.domain.ClientId;
import com.fitsync.coaching.domain.CoachId;
import com.fitsync.coaching.domain.SessionComment;
import com.fitsync.coaching.domain.SessionCommentRepository;
import java.sql.Timestamp;
import java.util.List;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

/** Adapter: coaches' comments in {@code coaching.session_comment}, one row each. */
@Component
class JdbcSessionCommentRepository implements SessionCommentRepository {

    private final JdbcClient jdbc;

    JdbcSessionCommentRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public void save(SessionComment comment) {
        jdbc.sql("""
                        INSERT INTO coaching.session_comment (id, coach_id, client_id, workout_id, text, created_at)
                        VALUES (?, ?, ?, ?, ?, ?)""")
                .params(comment.id(), comment.coach().value(), comment.client().value(), comment.workoutId(),
                        comment.text(), Timestamp.from(comment.createdAt()))
                .update();
    }

    @Override
    public List<SessionComment> findByClient(ClientId client) {
        return jdbc.sql("""
                        SELECT id, coach_id, client_id, workout_id, text, created_at FROM coaching.session_comment
                        WHERE client_id = ? ORDER BY created_at DESC""")
                .param(client.value())
                .query((row, number) -> new SessionComment(row.getObject("id", UUID.class),
                        new CoachId(row.getObject("coach_id", UUID.class)),
                        new ClientId(row.getObject("client_id", UUID.class)), row.getObject("workout_id", UUID.class),
                        row.getString("text"), row.getTimestamp("created_at").toInstant()))
                .list();
    }
}
