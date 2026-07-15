package com.challenge.notifications.exception;

/**
 * Thrown when a provider configuration builder receives missing or invalid fields.
 * Fail-fast API misuse — not used for provider delivery failures.
 */
public class InvalidConfigurationException extends RuntimeException {

    public InvalidConfigurationException(String message) {
        super(message);
    }

    public InvalidConfigurationException(String message, Throwable cause) {
        super(message, cause);
    }
}
