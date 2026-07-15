package com.challenge.notifications.event;

import java.time.Instant;

/**
 * In-memory status events published by the library. Sealed for exhaustive matching.
 */
public sealed interface NotificationEvent
        permits NotificationEvent.NotificationSent,
        NotificationEvent.NotificationFailed,
        NotificationEvent.NotificationRetrying {

    String notificationId();

    Instant timestamp();

    record NotificationSent(String notificationId, String provider, Instant timestamp)
            implements NotificationEvent {
    }

    record NotificationFailed(String notificationId, String provider, String reason, Instant timestamp)
            implements NotificationEvent {
    }

    record NotificationRetrying(String notificationId, int attempt, int maxAttempts, Instant timestamp)
            implements NotificationEvent {
    }
}
