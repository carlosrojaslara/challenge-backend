package com.challenge.notifications.core;

/**
 * Base type for all notifications.
 * <p>
 * Intentionally <strong>not</strong> sealed so external consumers can introduce
 * their own notification types and channels without modifying this library
 * (Open/Closed over compiler exhaustiveness).
 */
public interface Notification {

    /**
     * Unique identifier generated at build time, used to correlate results and events.
     */
    String getId();
}
