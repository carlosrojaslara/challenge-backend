package com.challenge.notifications.exception;

/**
 * Thrown when a notification builder receives missing or invalid fields.
 * Fail-fast API misuse — not used for provider delivery failures.
 */
public class InvalidNotificationException extends RuntimeException {

    public InvalidNotificationException(String message) {
        super(message);
    }

    public InvalidNotificationException(String message, Throwable cause) {
        super(message, cause);
    }
}
