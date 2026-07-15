package com.challenge.notifications.channel.sms;

import com.challenge.notifications.core.ErrorCode;
import com.challenge.notifications.core.NotificationChannel;
import com.challenge.notifications.core.NotificationResult;
import com.challenge.notifications.model.SmsNotification;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Instant;

/**
 * Simulated Twilio SMS channel. Logs a conceptual Messages API create call.
 */
final class TwilioSmsChannel implements NotificationChannel<SmsNotification> {

    private static final Logger log = LoggerFactory.getLogger(TwilioSmsChannel.class);
    private static final String PROVIDER = "twilio";

    private final TwilioConfig config;

    TwilioSmsChannel(TwilioConfig config) {
        this.config = config;
    }

    @Override
    public Class<SmsNotification> notificationType() {
        return SmsNotification.class;
    }

    @Override
    public NotificationResult send(SmsNotification notification) {
        try {
            log.info(
                    "Twilio POST /2010-04-01/Accounts/{}/Messages.json — id={}, to={}, from={}, config={}",
                    config.getAccountSid(),
                    notification.getId(),
                    notification.getPhoneNumber(),
                    config.getFromNumber(),
                    config
            );
            return new NotificationResult.Success(notification.getId(), PROVIDER, Instant.now());
        } catch (RuntimeException ex) {
            log.error("Twilio send failed for id={}", notification.getId(), ex);
            return new NotificationResult.Failure(
                    notification.getId(), PROVIDER, ErrorCode.PROVIDER_ERROR, ex.getMessage());
        }
    }
}
