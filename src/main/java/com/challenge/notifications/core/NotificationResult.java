package com.challenge.notifications.core;

import java.time.Instant;

/**
 * Outcome of a send attempt. Sealed so clients can exhaustively pattern-match.
 */
public sealed interface NotificationResult
        permits NotificationResult.Success, NotificationResult.Failure {

    String notificationId();

    String provider();

    record Success(String notificationId, String provider, Instant timestamp)
            implements NotificationResult {
    }

    record Failure(String notificationId, String provider, ErrorCode code, String reason)
            implements NotificationResult {
    }
}
