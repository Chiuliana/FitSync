package com.fitsync.social.infrastructure;

import com.fitsync.sharedkernel.DomainEventDispatcher;
import com.fitsync.sharedkernel.DomainEventHandler;
import com.fitsync.social.domain.ChallengeFinished;
import com.fitsync.social.domain.ChallengeInvited;
import com.fitsync.social.domain.UserId;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Publishes the public {@code social.contracts} copies of the challenge events other modules react to (ADR 0004):
 * one observer per event, each turning the domain event into its copy with JDK types only.
 */
@Configuration
class PublicChallengeEventsPublisher {

    @Bean
    DomainEventHandler<ChallengeInvited> publicChallengeInvitedPublisher(DomainEventDispatcher events) {
        return new DomainEventHandler<>() {
            @Override
            public Class<ChallengeInvited> eventType() {
                return ChallengeInvited.class;
            }

            @Override
            public void handle(ChallengeInvited event) {
                events.dispatch(new com.fitsync.social.contracts.ChallengeInvited(event.challengeId().value(),
                        event.creatorId().value(), event.invitedId().value(), event.goal().workouts(),
                        event.goal().days(), event.startDate(), event.occurredOn()));
            }
        };
    }

    @Bean
    DomainEventHandler<ChallengeFinished> publicChallengeFinishedPublisher(DomainEventDispatcher events) {
        return new DomainEventHandler<>() {
            @Override
            public Class<ChallengeFinished> eventType() {
                return ChallengeFinished.class;
            }

            @Override
            public void handle(ChallengeFinished event) {
                events.dispatch(new com.fitsync.social.contracts.ChallengeFinished(event.challengeId().value(),
                        event.participants().stream().map(UserId::value).toList(),
                        event.achievers().stream().map(UserId::value).toList(), event.occurredOn()));
            }
        };
    }
}
