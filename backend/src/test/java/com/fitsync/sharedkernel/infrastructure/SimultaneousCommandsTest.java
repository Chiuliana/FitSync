package com.fitsync.sharedkernel.infrastructure;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fitsync.TestcontainersConfiguration;
import com.fitsync.coaching.application.InviteClientCommand;
import com.fitsync.coaching.domain.CoachingErrors;
import com.fitsync.identity.application.RegisterUserCommand;
import com.fitsync.identity.domain.IdentityErrors;
import com.fitsync.sharedkernel.Command;
import com.fitsync.sharedkernel.CommandDispatcher;
import com.fitsync.sharedkernel.Result;
import jakarta.persistence.EntityManager;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * The same command twice at the same moment, e.g. a double tap. Both find nothing stored yet, so both insert, and a
 * unique constraint lets only one through: the other gets the use case's own "already exists", not a server error.
 */
@SpringBootTest
@Import(TestcontainersConfiguration.class)
class SimultaneousCommandsTest {

    @Autowired
    CommandDispatcher commands;

    @Autowired
    PlatformTransactionManager transactions;

    @Autowired
    EntityManager entityManager;

    @Test
    void twoRegistrationsWithTheSameEmail() throws Exception {
        assertThat(secondOf(register("CLIENT", UUID.randomUUID()))).isEqualTo(Result.failure(IdentityErrors.EMAIL_TAKEN));
    }

    @Test
    void twoInvitationsOfTheSameClient() throws Exception {
        var coach = commands.dispatch(register("COACH", UUID.randomUUID())).orElseThrow();
        var client = commands.dispatch(register("CLIENT", UUID.randomUUID())).orElseThrow();

        assertThat(secondOf(new InviteClientCommand(coach.userId(), client.email())))
                .isEqualTo(Result.failure(CoachingErrors.ALREADY_LINKED));
    }

    /** Sends the command, and once more from another thread while the first one is not committed yet. */
    private <R> R secondOf(Command<R> command) throws Exception {
        CompletableFuture<R> waiting = new TransactionTemplate(transactions).execute(_ -> {
            commands.dispatch(command);
            entityManager.flush();
            var second = CompletableFuture.supplyAsync(() -> commands.dispatch(command));
            assertThatThrownBy(() -> second.get(1, TimeUnit.SECONDS)).isInstanceOf(TimeoutException.class);
            return second;
        });
        return waiting.get(10, TimeUnit.SECONDS);
    }

    private static RegisterUserCommand register(String role, UUID name) {
        return new RegisterUserCommand("user-" + name + "@example.com", "gym-2026", role);
    }
}
