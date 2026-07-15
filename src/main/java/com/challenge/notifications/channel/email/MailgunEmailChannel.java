package com.challenge.notifications.channel.email;

import com.challenge.notifications.core.ErrorCode;
import com.challenge.notifications.core.NotificationChannel;
import com.challenge.notifications.core.NotificationResult;
import com.challenge.notifications.model.EmailNotification;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Instant;

/**
 * Simulated Mailgun email channel. Logs a conceptual messages API call.
 */
final class MailgunEmailChannel implements NotificationChannel<EmailNotification> {

    private static final Logger log = LoggerFactory.getLogger(MailgunEmailChannel.class);
    private static final String PROVIDER = "mailgun";

    private final MailgunConfig config;

    MailgunEmailChannel(MailgunConfig config) {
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
                    "Mailgun POST /v3/{}/messages — id={}, to={}, from={}, subject={}, config={}",
                    config.getDomain(),
                    notification.getId(),
                    notification.getTo(),
                    notification.getFrom(),
                    notification.getSubject(),
                    config
            );
            return new NotificationResult.Success(notification.getId(), PROVIDER, Instant.now());
        } catch (RuntimeException ex) {
            log.error("Mailgun send failed for id={}", notification.getId(), ex);
            return new NotificationResult.Failure(
                    notification.getId(), PROVIDER, ErrorCode.PROVIDER_ERROR, ex.getMessage());
        }
    }
}
