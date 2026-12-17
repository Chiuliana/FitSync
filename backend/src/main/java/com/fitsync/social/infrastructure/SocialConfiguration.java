package com.fitsync.social.infrastructure;

import com.fitsync.metrics.contracts.BodyWeights;
import com.fitsync.sharedkernel.DomainEventDispatcher;
import com.fitsync.social.application.AdvanceChallengesHandler;
import com.fitsync.social.application.AnswerFriendRequestHandler;
import com.fitsync.social.application.CancelChallengeHandler;
import com.fitsync.social.application.CreateChallengeHandler;
import com.fitsync.social.application.ChangePrivacyHandler;
import com.fitsync.social.application.GetChallengesHandler;
import com.fitsync.social.application.GetFriendsHandler;
import com.fitsync.social.application.GetPrivacyHandler;
import com.fitsync.social.application.GetUserProgressHandler;
import com.fitsync.social.application.InviteToChallengeHandler;
import com.fitsync.social.application.JoinChallengeHandler;
import com.fitsync.social.application.RecordChallengeWorkoutHandler;
import com.fitsync.social.application.SendFriendRequestHandler;
import com.fitsync.social.domain.ChallengeRepository;
import com.fitsync.social.domain.CoachDirectory;
import com.fitsync.social.domain.FriendshipRepository;
import com.fitsync.social.domain.PrivacySettingsRepository;
import com.fitsync.social.domain.ProgressReaders;
import com.fitsync.social.domain.RelationshipResolver;
import com.fitsync.social.domain.UserDirectory;
import com.fitsync.training.contracts.PersonalRecords;
import com.fitsync.training.contracts.Workouts;
import java.time.Clock;
import com.fitsync.social.application.BlockUserHandler;
import com.fitsync.social.application.GetBlocksHandler;
import com.fitsync.social.domain.BlockRepository;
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
                                                      Clock clock, BlockRepository blocks) {
        return new SendFriendRequestHandler(friendships, users, clock, blocks);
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
    RelationshipResolver relationshipResolver(FriendshipRepository friendships, CoachDirectory coaches,
                                              BlockRepository blocks) {
        return new RelationshipResolver(friendships, coaches, blocks);
    }

    /** The real reader is created here and is not a bean, so nobody can ask Spring for progress without the proxy. */
    @Bean
    ProgressReaders progressReaders(BodyWeights bodyWeights, Workouts workouts, PersonalRecords records, Clock clock,
                                    PrivacySettingsRepository settings, RelationshipResolver relationships) {
        return new ProgressReaders(new DefaultProgressReader(bodyWeights, workouts, records, clock), settings,
                relationships);
    }

    @Bean
    GetUserProgressHandler getUserProgressHandler(ProgressReaders readers) {
        return new GetUserProgressHandler(readers);
    }

    /** Challenges (FR-22). */
    @Bean
    CreateChallengeHandler createChallengeHandler(ChallengeRepository challenges, UserDirectory users, Clock clock) {
        return new CreateChallengeHandler(challenges, users, clock);
    }

    @Bean
    InviteToChallengeHandler inviteToChallengeHandler(ChallengeRepository challenges,
                                                      FriendshipRepository friendships, UserDirectory users,
                                                      DomainEventDispatcher events, Clock clock) {
        return new InviteToChallengeHandler(challenges, friendships, users, events, clock);
    }

    @Bean
    JoinChallengeHandler joinChallengeHandler(ChallengeRepository challenges, UserDirectory users,
                                              DomainEventDispatcher events) {
        return new JoinChallengeHandler(challenges, users, events);
    }

    @Bean
    CancelChallengeHandler cancelChallengeHandler(ChallengeRepository challenges, UserDirectory users,
                                                  DomainEventDispatcher events) {
        return new CancelChallengeHandler(challenges, users, events);
    }

    @Bean
    GetChallengesHandler getChallengesHandler(ChallengeRepository challenges, UserDirectory users) {
        return new GetChallengesHandler(challenges, users);
    }

    /** Challenge progress (Training's public {@code WorkoutCompleted}) and the scheduled job (FR-22). */
    @Bean
    RecordChallengeWorkoutHandler recordChallengeWorkoutHandler(ChallengeRepository challenges, Clock clock) {
        return new RecordChallengeWorkoutHandler(challenges, clock);
    }

    @Bean
    AdvanceChallengesHandler advanceChallengesHandler(ChallengeRepository challenges, DomainEventDispatcher events,
                                                      Clock clock) {
        return new AdvanceChallengesHandler(challenges, events, clock);
    }

    @Bean
    BlockUserHandler blockUserHandler(BlockRepository blocks, FriendshipRepository friendships,
                                      ChallengeRepository challenges, UserDirectory users, Clock clock) {
        return new BlockUserHandler(blocks, friendships, challenges, users, clock);
    }

    @Bean
    GetBlocksHandler getBlocksHandler(BlockRepository blocks, UserDirectory users) {
        return new GetBlocksHandler(blocks, users);
    }
}
