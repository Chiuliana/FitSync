package com.fitsync.social.infrastructure;

import com.fitsync.social.application.AnswerFriendRequestHandler;
import com.fitsync.social.application.ChangePrivacyHandler;
import com.fitsync.social.application.GetFriendsHandler;
import com.fitsync.social.application.GetPrivacyHandler;
import com.fitsync.social.application.GetUserProgressHandler;
import com.fitsync.social.application.SendFriendRequestHandler;
import com.fitsync.social.domain.CoachDirectory;
import com.fitsync.social.domain.FriendshipRepository;
import com.fitsync.social.domain.PrivacySettingsRepository;
import com.fitsync.social.domain.ProgressReader;
import com.fitsync.social.domain.RelationshipResolver;
import com.fitsync.social.domain.UserDirectory;
import java.time.Clock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Wires the Social use cases. The application layer has no Spring annotations (specification, section 6), so its
 * handlers become beans here; command handlers are then found by the {@code CommandDispatcher}.
 */
@Configuration
class SocialConfiguration {

    /** Friend requests (FR-19). */
    @Bean
    SendFriendRequestHandler sendFriendRequestHandler(FriendshipRepository friendships, UserDirectory users,
                                                      Clock clock) {
        return new SendFriendRequestHandler(friendships, users, clock);
    }

    @Bean
    AnswerFriendRequestHandler answerFriendRequestHandler(FriendshipRepository friendships, UserDirectory users,
                                                          Clock clock) {
        return new AnswerFriendRequestHandler(friendships, users, clock);
    }

    @Bean
    GetFriendsHandler getFriendsHandler(FriendshipRepository friendships, UserDirectory users) {
        return new GetFriendsHandler(friendships, users);
    }

    /** Privacy settings (FR-20). */
    @Bean
    ChangePrivacyHandler changePrivacyHandler(PrivacySettingsRepository settings) {
        return new ChangePrivacyHandler(settings);
    }

    @Bean
    GetPrivacyHandler getPrivacyHandler(PrivacySettingsRepository settings) {
        return new GetPrivacyHandler(settings);
    }

    /** A client's progress, seen through the privacy Proxy (FR-20). */
    @Bean
    RelationshipResolver relationshipResolver(FriendshipRepository friendships, CoachDirectory coaches) {
        return new RelationshipResolver(friendships, coaches);
    }

    /** {@code realReader} is the only {@link ProgressReader} bean: the {@code DefaultProgressReader}. */
    @Bean
    GetUserProgressHandler getUserProgressHandler(ProgressReader realReader, PrivacySettingsRepository settings,
                                                  RelationshipResolver relationships) {
        return new GetUserProgressHandler(realReader, settings, relationships);
    }
}
