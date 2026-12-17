package com.fitsync.coaching.infrastructure;

import com.fitsync.coaching.application.AnswerInvitationHandler;
import com.fitsync.coaching.application.AssignPlanHandler;
import com.fitsync.coaching.application.CreatePlanTemplateHandler;
import com.fitsync.coaching.application.EndCoachLinkHandler;
import com.fitsync.coaching.application.GetClientProgressHandler;
import com.fitsync.coaching.application.GetCoachLinksHandler;
import com.fitsync.coaching.application.GetMyPlanHandler;
import com.fitsync.coaching.application.GetPlanTemplateHandler;
import com.fitsync.coaching.application.GetSuggestionQueueHandler;
import com.fitsync.coaching.application.ReviewClientSuggestionHandler;
import com.fitsync.coaching.application.InviteClientHandler;
import com.fitsync.coaching.application.LeaveCoachingHandler;
import com.fitsync.coaching.domain.BodyWeightLog;
import com.fitsync.coaching.domain.CoachClientRepository;
import com.fitsync.coaching.domain.ExerciseCatalog;
import com.fitsync.coaching.domain.PlanAssignmentRepository;
import com.fitsync.coaching.domain.PlanTemplateRepository;
import com.fitsync.coaching.domain.SuggestionReviews;
import com.fitsync.coaching.domain.TrainingLog;
import com.fitsync.coaching.domain.UserDirectory;
import com.fitsync.sharedkernel.DomainEventDispatcher;
import java.time.Clock;
import com.fitsync.coaching.application.CommentOnSessionHandler;
import com.fitsync.coaching.application.GetSessionCommentsHandler;
import com.fitsync.coaching.domain.SessionCommentRepository;
import com.fitsync.coaching.domain.WorkoutOwnership;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Wires the Coaching use cases. The application layer has no Spring annotations (specification, section 6), so its
 * handlers are created here; command handlers are found by the {@code CommandDispatcher} automatically.
 */
@Configuration
class CoachingConfiguration {

    /** Plan templates: Builder (pattern 1) (FR-16). */
    @Bean
    CreatePlanTemplateHandler createPlanTemplateHandler(PlanTemplateRepository templates, ExerciseCatalog catalog,
                                                        Clock clock) {
        return new CreatePlanTemplateHandler(templates, catalog, clock);
    }

    @Bean
    GetPlanTemplateHandler getPlanTemplateHandler(PlanTemplateRepository templates) {
        return new GetPlanTemplateHandler(templates);
    }

    /** Coach–client links: invite and accept (decision of week 5). */
    @Bean
    InviteClientHandler inviteClientHandler(CoachClientRepository links, UserDirectory users, Clock clock) {
        return new InviteClientHandler(links, users, clock);
    }

    @Bean
    AnswerInvitationHandler answerInvitationHandler(CoachClientRepository links, UserDirectory users, Clock clock) {
        return new AnswerInvitationHandler(links, users, clock);
    }

    @Bean
    EndCoachLinkHandler endCoachLinkHandler(CoachClientRepository links, UserDirectory users, Clock clock) {
        return new EndCoachLinkHandler(links, users, clock);
    }

    @Bean
    LeaveCoachingHandler leaveCoachingHandler(CoachClientRepository links, Clock clock) {
        return new LeaveCoachingHandler(links, clock);
    }

    /** Plan assignment: Prototype (pattern 2) (FR-17). */
    @Bean
    AssignPlanHandler assignPlanHandler(PlanTemplateRepository templates, PlanAssignmentRepository assignments,
                                        CoachClientRepository links, DomainEventDispatcher events, Clock clock) {
        return new AssignPlanHandler(templates, assignments, links, events, clock);
    }

    @Bean
    GetMyPlanHandler getMyPlanHandler(PlanAssignmentRepository assignments, PlanTemplateRepository templates) {
        return new GetMyPlanHandler(assignments, templates);
    }

    @Bean
    GetCoachLinksHandler getCoachLinksHandler(CoachClientRepository links, UserDirectory users) {
        return new GetCoachLinksHandler(links, users);
    }

    @Bean
    ReviewClientSuggestionHandler reviewClientSuggestionHandler(CoachClientRepository links,
                                                                SuggestionReviews reviews, UserDirectory users) {
        return new ReviewClientSuggestionHandler(links, reviews, users);
    }

    @Bean
    GetSuggestionQueueHandler getSuggestionQueueHandler(CoachClientRepository links, SuggestionReviews reviews,
                                                        UserDirectory users) {
        return new GetSuggestionQueueHandler(links, reviews, users);
    }

    @Bean
    GetClientProgressHandler getClientProgressHandler(CoachClientRepository links, TrainingLog training,
                                                      BodyWeightLog bodyWeights, SuggestionReviews suggestions,
                                                      UserDirectory users, Clock clock) {
        return new GetClientProgressHandler(links, training, bodyWeights, suggestions, users, clock);
    }

    @Bean
    CommentOnSessionHandler commentOnSessionHandler(CoachClientRepository links, WorkoutOwnership workouts,
                                                    SessionCommentRepository comments, UserDirectory users,
                                                    Clock clock) {
        return new CommentOnSessionHandler(links, workouts, comments, users, clock);
    }

    @Bean
    GetSessionCommentsHandler getSessionCommentsHandler(CoachClientRepository links, SessionCommentRepository comments,
                                                        UserDirectory users) {
        return new GetSessionCommentsHandler(links, comments, users);
    }
}
