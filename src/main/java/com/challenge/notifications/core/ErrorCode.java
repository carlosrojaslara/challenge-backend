package com.challenge.notifications.core;

/**
 * Machine-readable failure categories for {@link NotificationResult.Failure}.
 */
public enum ErrorCode {
    PROVIDER_ERROR,
    INVALID_RECIPIENT,
    RATE_LIMITED,
    CHANNEL_NOT_CONFIGURED,
    UNEXPECTED
}
