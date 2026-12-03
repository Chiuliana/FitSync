package com.fitsync.coaching.infrastructure;

import com.fitsync.coaching.application.AnswerInvitationHandler;
import com.fitsync.coaching.application.CreatePlanTemplateHandler;
import com.fitsync.coaching.application.GetCoachLinksHandler;
import com.fitsync.coaching.application.GetPlanTemplateHandler;
import com.fitsync.coaching.application.InviteClientHandler;
import com.fitsync.coaching.domain.CoachClientRepository;
import com.fitsync.coaching.domain.ExerciseCatalog;
import com.fitsync.coaching.domain.PlanTemplateRepository;
import com.fitsync.coaching.domain.UserDirectory;
import java.time.Clock;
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
    GetCoachLinksHandler getCoachLinksHandler(CoachClientRepository links, UserDirectory users) {
        return new GetCoachLinksHandler(links, users);
    }
}
