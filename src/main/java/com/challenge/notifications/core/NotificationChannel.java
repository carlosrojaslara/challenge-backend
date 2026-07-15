package com.challenge.notifications.core;

/**
 * Strategy for delivering a specific {@link Notification} subtype.
 * <p>
 * Open interface: providers (SendGrid, Twilio, FCM, or custom) implement this
 * contract. Swapping providers is a one-line change in client configuration.
 *
 * @param <T> concrete notification type this channel can send
 */
public interface NotificationChannel<T extends Notification> {

    /**
     * Runtime type key used by {@link NotificationService} for dispatch.
     */
    Class<T> notificationType();

    /**
     * Attempts to deliver the notification and returns a structured result.
     */
    NotificationResult send(T notification);
}
