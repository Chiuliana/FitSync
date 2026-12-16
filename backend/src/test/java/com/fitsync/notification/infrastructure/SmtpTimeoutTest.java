package com.fitsync.notification.infrastructure;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;

import java.net.InetAddress;
import java.net.ServerSocket;
import java.time.Duration;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.mail.autoconfigure.MailSenderAutoConfiguration;
import org.springframework.boot.test.context.ConfigDataApplicationContextInitializer;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.mail.MailException;
import org.springframework.mail.MailSender;
import org.springframework.mail.SimpleMailMessage;

/** With the timeouts of application.yml, a mail server that accepts the connection and stays silent is given up on. */
class SmtpTimeoutTest {

    @Test
    void aSilentMailServerIsGivenUpOn() throws Exception {
        try (var silent = new ServerSocket(0, 1, InetAddress.getLoopbackAddress())) {      // never answers
            new ApplicationContextRunner()
                    .withInitializer(new ConfigDataApplicationContextInitializer())
                    .withConfiguration(AutoConfigurations.of(MailSenderAutoConfiguration.class))
                    .withPropertyValues("spring.mail.host=" + silent.getInetAddress().getHostAddress(),
                            "spring.mail.port=" + silent.getLocalPort())
                    .run(context -> {
                        assertThat(context).hasSingleBean(MailSender.class);
                        var email = new SimpleMailMessage();
                        email.setFrom("noreply@fitsync.local");
                        email.setTo("ana@example.com");
                        assertTimeoutPreemptively(Duration.ofSeconds(15), () ->
                                assertThatThrownBy(() -> context.getBean(MailSender.class).send(email))
                                        .isInstanceOf(MailException.class));
                    });
        }
    }
}
