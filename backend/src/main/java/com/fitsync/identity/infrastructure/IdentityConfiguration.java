package com.fitsync.identity.infrastructure;

import com.fitsync.identity.application.GetProfileHandler;
import com.fitsync.identity.application.LogInHandler;
import com.fitsync.identity.application.LogOutHandler;
import com.fitsync.identity.application.RefreshSessionHandler;
import com.fitsync.identity.application.SessionIssuer;
import com.fitsync.identity.application.RegisterUserHandler;
import com.fitsync.identity.application.UpdateProfileHandler;
import com.fitsync.identity.domain.AccessTokenIssuer;
import com.fitsync.identity.domain.PasswordHasher;
import com.fitsync.identity.domain.ProfileRepository;
import com.fitsync.identity.domain.RefreshTokenRepository;
import com.fitsync.identity.domain.UserRepository;
import com.fitsync.sharedkernel.DomainEventDispatcher;
import java.time.Clock;
import com.fitsync.identity.application.AdministerUserHandler;
import com.fitsync.identity.application.ListUsersHandler;
import com.fitsync.identity.application.DeleteAccountHandler;
import com.fitsync.identity.application.ExportMyDataHandler;
import com.fitsync.sharedkernel.PersonalData;
import java.util.List;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Plugs the Identity use cases into Spring. The handlers live in the application layer and carry no Spring
 * annotations, so they are declared here; Spring passes in the adapters that implement their ports, and the
 * command dispatcher discovers them as {@code CommandHandler} beans.
 */
@Configuration(proxyBeanMethods = false)
class IdentityConfiguration {

    @Bean
    RegisterUserHandler registerUserHandler(UserRepository users, PasswordHasher passwordHasher,
                                            DomainEventDispatcher events, Clock clock) {
        return new RegisterUserHandler(users, passwordHasher, events, clock);
    }

    @Bean
    SessionIssuer sessionIssuer(AccessTokenIssuer accessTokens, RefreshTokenRepository refreshTokens, Clock clock,
                                JwtProperties jwt) {
        return new SessionIssuer(accessTokens, refreshTokens, clock, jwt.refreshTokenTtl());
    }

    @Bean
    LogInHandler logInHandler(UserRepository users, PasswordHasher passwordHasher, SessionIssuer sessions) {
        return new LogInHandler(users, passwordHasher, sessions);
    }

    @Bean
    RefreshSessionHandler refreshSessionHandler(UserRepository users, RefreshTokenRepository refreshTokens,
                                                SessionIssuer sessions) {
        return new RefreshSessionHandler(users, refreshTokens, sessions);
    }

    @Bean
    LogOutHandler logOutHandler(RefreshTokenRepository refreshTokens, SessionIssuer sessions) {
        return new LogOutHandler(refreshTokens, sessions);
    }

    @Bean
    UpdateProfileHandler updateProfileHandler(ProfileRepository profiles, DomainEventDispatcher events, Clock clock) {
        return new UpdateProfileHandler(profiles, events, clock);
    }

    @Bean
    GetProfileHandler getProfileHandler(ProfileRepository profiles, Clock clock) {
        return new GetProfileHandler(profiles, clock);
    }

    @Bean
    ListUsersHandler listUsersHandler(UserRepository users) {
        return new ListUsersHandler(users);
    }

    @Bean
    AdministerUserHandler administerUserHandler(UserRepository users, DomainEventDispatcher events, Clock clock) {
        return new AdministerUserHandler(users, events, clock);
    }

    @Bean
    ExportMyDataHandler exportMyDataHandler(List<PersonalData> modules, Clock clock) {
        return new ExportMyDataHandler(modules, clock);
    }

    @Bean
    DeleteAccountHandler deleteAccountHandler(UserRepository users, PasswordHasher passwordHasher,
                                              List<PersonalData> modules) {
        return new DeleteAccountHandler(users, passwordHasher, modules);
    }
}
