package com.fitsync.coaching.domain;

import java.util.List;

/** Port: where coaches' comments on sessions are kept. */
public interface SessionCommentRepository {

    void save(SessionComment comment);

    /** The comments on a client's sessions, the newest first. */
    List<SessionComment> findByClient(ClientId client);
}
