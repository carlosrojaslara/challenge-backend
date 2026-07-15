package com.challenge.notifications.channel.push;

import com.challenge.notifications.core.ErrorCode;
import com.challenge.notifications.core.NotificationChannel;
import com.challenge.notifications.core.NotificationResult;
import com.challenge.notifications.model.PushNotification;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Instant;

/**
 * Simulated FCM push channel. Logs a conceptual send to the FCM HTTP v1 API.
 */
final class FcmPushChannel implements NotificationChannel<PushNotification> {

    private static final Logger log = LoggerFactory.getLogger(FcmPushChannel.class);
    private static final String PROVIDER = "fcm";

    private final FcmConfig config;

    FcmPushChannel(FcmConfig config) {
        this.config = config;
    }

    @Override
    public Class<PushNotification> notificationType() {
        return PushNotification.class;
    }

    @Override
    public NotificationResult send(PushNotification notification) {
        try {
            log.info(
                    "FCM POST /v1/projects/{}/messages:send — id={}, title={}, dataKeys={}, config={}",
                    config.getProjectId(),
                    notification.getId(),
                    notification.getTitle(),
                    notification.getData().keySet(),
                    config
            );
            return new NotificationResult.Success(notification.getId(), PROVIDER, Instant.now());
        } catch (RuntimeException ex) {
            log.error("FCM send failed for id={}", notification.getId(), ex);
            return new NotificationResult.Failure(
                    notification.getId(), PROVIDER, ErrorCode.PROVIDER_ERROR, ex.getMessage());
        }
    }
}
