package com.challenge.notifications.core;

import java.util.List;
import java.util.concurrent.CompletableFuture;

/**
 * Client-facing abstraction for sending notifications.
 * <p>
 * Depend on this interface (not {@link NotificationService}) so callers stay
 * decoupled from the concrete facade and can inject/mocks easily.
 */
public interface NotificationSender extends AutoCloseable {

    /**
     * Synchronously sends a notification through the registered channel for its type.
     */
    NotificationResult send(Notification notification);

    /**
     * Asynchronous send.
     */
    CompletableFuture<NotificationResult> sendAsync(Notification notification);

    /**
     * Sends all notifications asynchronously and completes with every result (order preserved).
     */
    CompletableFuture<List<NotificationResult>> sendBatch(List<? extends Notification> notifications);

    /**
     * Releases resources owned by this sender (e.g. internal executor).
     */
    void shutdown();

    @Override
    void close();
}
