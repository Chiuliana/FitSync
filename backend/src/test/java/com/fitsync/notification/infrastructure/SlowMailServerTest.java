package com.fitsync.notification.infrastructure;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;

import com.fitsync.TestcontainersConfiguration;
import com.fitsync.identity.application.RegisterUserCommand;
import com.fitsync.notification.application.NotifyCommand;
import com.fitsync.notification.domain.NotificationType;
import com.fitsync.sharedkernel.CommandDispatcher;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSenderImpl;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

/**
 * A mail server that accepts an email and does not answer (FR-24): whoever caused the notification does not wait for
 * it. Nothing here measures time: the mail server answers only when the test lets it.
 */
@SpringBootTest
@Import(TestcontainersConfiguration.class)
class SlowMailServerTest {

    @MockitoBean
    JavaMailSenderImpl mail;

    @Autowired
    CommandDispatcher commands;

    @Test
    void theUsersRequestDoesNotWaitForTheMailServer() throws Exception {
        var reached = new CountDownLatch(1);
        var serverAnswers = new CountDownLatch(1);
        var sent = new CountDownLatch(1);
        doAnswer(_ -> {
            reached.countDown();
            serverAnswers.await(5, TimeUnit.SECONDS);
            sent.countDown();
            return null;
        }).when(mail).send(any(SimpleMailMessage.class));
        var ana = commands.dispatch(new RegisterUserCommand("user-" + UUID.randomUUID() + "@example.com", "gym-2026",
                "CLIENT")).orElseThrow();

        commands.dispatch(new NotifyCommand(ana.userId(), NotificationType.PERSONAL_RECORD, "New record", "85 kg"));

        assertThat(sent.getCount()).as("the command returned before the mail server answered").isEqualTo(1);
        assertThat(reached.await(5, TimeUnit.SECONDS)).isTrue();          // the email is on its way, in the background
        serverAnswers.countDown();
        assertThat(sent.await(5, TimeUnit.SECONDS)).isTrue();
    }
}
