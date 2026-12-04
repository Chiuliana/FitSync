package com.fitsync.notification.infrastructure;

import com.fitsync.notification.domain.Delivery;
import com.fitsync.notification.domain.DeliveryFailedException;
import com.fitsync.notification.domain.Message;
import com.fitsync.notification.domain.NotificationSender;
import org.springframework.mail.MailException;
import org.springframework.mail.MailSender;
import org.springframework.mail.SimpleMailMessage;

/**
 * <b>Factory Method – a Concrete Product</b>, and <b>Decorator – the Concrete Component.</b> Sends a plain-text email
 * through Spring's {@link MailSender} (SMTP; Mailpit in development). It only sends: logging, retries and the rate
 * limit are added around it by decorators.
 */
final class SmtpEmailSender implements NotificationSender {

    static final String SIGNATURE = "\n\n— FitSync";

    private final MailSender mail;
    private final String from;

    SmtpEmailSender(MailSender mail, String from) {
        this.mail = mail;
        this.from = from;
    }

    @Override
    public Delivery send(Message message) {
        var address = message.emailAddress();
        if (address.isEmpty()) {
            return Delivery.NO_ADDRESS;
        }
        var email = new SimpleMailMessage();
        email.setFrom(from);
        email.setTo(address.get());
        email.setSubject(message.title());
        email.setText(message.body() + SIGNATURE);
        try {
            mail.send(email);
            return Delivery.SENT;
        } catch (MailException failure) {
            throw new DeliveryFailedException("The mail server did not accept the email", failure);
        }
    }
}
