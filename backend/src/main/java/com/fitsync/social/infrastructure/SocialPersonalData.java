package com.fitsync.social.infrastructure;

import com.fitsync.sharedkernel.PersonalData;
import com.fitsync.social.domain.ChallengeRepository;
import com.fitsync.social.domain.UserId;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

/**
 * GDPR (FR-30): friendships, blocks, privacy settings and challenges. Challenges the user created are deleted; in
 * other people's challenges only the user's place goes, through the {@code Challenge} aggregate, which keeps the
 * remaining participants in order.
 */
@Component
class SocialPersonalData implements PersonalData {

    private final JdbcClient jdbc;
    private final ChallengeRepository challenges;

    SocialPersonalData(JdbcClient jdbc, ChallengeRepository challenges) {
        this.jdbc = jdbc;
        this.challenges = challenges;
    }

    @Override
    public String module() {
        return "social";
    }

    @Override
    public Map<String, List<Map<String, Object>>> export(UUID userId) {
        var data = new LinkedHashMap<String, List<Map<String, Object>>>();
        data.put("friendships", jdbc.sql("SELECT * FROM social.friendship WHERE requester_id = ? OR addressee_id = ?")
                .params(userId, userId).query().listOfRows());
        data.put("blocks", rows("SELECT * FROM social.user_block WHERE blocker_id = ?", userId));
        data.put("privacy", rows("SELECT * FROM social.privacy_setting WHERE user_id = ?", userId));
        data.put("challengesCreated", rows("SELECT * FROM social.challenge WHERE creator_id = ?", userId));
        data.put("challengePlaces", rows("SELECT * FROM social.challenge_participant WHERE user_id = ?", userId));
        return data;
    }

    @Override
    public void erase(UUID userId) {
        jdbc.sql("DELETE FROM social.friendship WHERE requester_id = ? OR addressee_id = ?").params(userId, userId).update();
        jdbc.sql("DELETE FROM social.user_block WHERE blocker_id = ? OR blocked_id = ?").params(userId, userId).update();
        jdbc.sql("DELETE FROM social.privacy_setting WHERE user_id = ?").param(userId).update();
        jdbc.sql("DELETE FROM social.challenge WHERE creator_id = ?").param(userId).update();       // places cascade
        var user = new UserId(userId);
        for (var challenge : challenges.findByUserForChange(user)) {
            challenge.removeDeletedUser(user);
            challenges.save(challenge);
        }
    }

    private List<Map<String, Object>> rows(String sql, UUID userId) {
        return jdbc.sql(sql).param(userId).query().listOfRows();
    }
}
