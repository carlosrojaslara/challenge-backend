package com.challenge.notifications.channel.email;

import com.challenge.notifications.core.ErrorCode;
import com.challenge.notifications.core.NotificationChannel;
import com.challenge.notifications.core.NotificationResult;
import com.challenge.notifications.model.EmailNotification;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Instant;

/**
 * Simulated SendGrid email channel. Logs a conceptual POST to /v3/mail/send.
 */
final class SendGridEmailChannel implements NotificationChannel<EmailNotification> {

    private static final Logger log = LoggerFactory.getLogger(SendGridEmailChannel.class);
    private static final String PROVIDER = "sendgrid";

    private final SendGridConfig config;

    SendGridEmailChannel(SendGridConfig config) {
        this.config = config;
    }

    @Override
    public Class<EmailNotification> notificationType() {
        return EmailNotification.class;
    }

    @Override
    public NotificationResult send(EmailNotification notification) {
        try {
            log.info(
                    "SendGrid POST /v3/mail/send — id={}, to={}, from={}, subject={}, hasHtml={}, config={}",
                    notification.getId(),
                    notification.getTo(),
                    notification.getFrom(),
                    notification.getSubject(),
                    notification.getHtmlBody() != null,
                    config
            );
            return new NotificationResult.Success(notification.getId(), PROVIDER, Instant.now());
        } catch (RuntimeException ex) {
            log.error("SendGrid send failed for id={}", notification.getId(), ex);
            return new NotificationResult.Failure(
                    notification.getId(), PROVIDER, ErrorCode.PROVIDER_ERROR, ex.getMessage());
        }
    }
}
