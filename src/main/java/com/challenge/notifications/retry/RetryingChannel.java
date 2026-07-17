package com.challenge.notifications.retry;

import com.challenge.notifications.core.Notification;
import com.challenge.notifications.core.NotificationChannel;
import com.challenge.notifications.core.NotificationResult;
import com.challenge.notifications.event.NotificationEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Instant;
import java.util.Objects;
import java.util.function.Consumer;

/**
 * Decorator that retries a delegate channel with exponential backoff.
 * Does not alter base channel implementations — wrap only when needed.
 *
 * @param <T> notification type
 */
public final class RetryingChannel<T extends Notification> implements NotificationChannel<T> {

    private static final Logger log = LoggerFactory.getLogger(RetryingChannel.class);

    private final NotificationChannel<T> delegate;
    private final RetryPolicy policy;
    private final Consumer<NotificationEvent> eventPublisher;
    private final Sleeper sleeper;

    public RetryingChannel(NotificationChannel<T> delegate, RetryPolicy policy) {
        this(delegate, policy, event -> {
        }, Thread::sleep);
    }

    public RetryingChannel(
            NotificationChannel<T> delegate,
            RetryPolicy policy,
            Consumer<NotificationEvent> eventPublisher) {
        this(delegate, policy, eventPublisher, Thread::sleep);
    }

    RetryingChannel(
            NotificationChannel<T> delegate,
            RetryPolicy policy,
            Consumer<NotificationEvent> eventPublisher,
            Sleeper sleeper) {
        this.delegate = Objects.requireNonNull(delegate, "delegate");
        this.policy = Objects.requireNonNull(policy, "policy");
        this.eventPublisher = Objects.requireNonNull(eventPublisher, "eventPublisher");
        this.sleeper = Objects.requireNonNull(sleeper, "sleeper");
    }

    /**
     * Returns a copy wired to the given event publisher (used by {@code NotificationService} / {@link com.challenge.notifications.core.NotificationSender}).
     */
    public RetryingChannel<T> withEventPublisher(Consumer<NotificationEvent> publisher) {
        return new RetryingChannel<>(delegate, policy, publisher, sleeper);
    }

    public static <T extends Notification> RetryingChannel<T> wrap(
            NotificationChannel<T> delegate, RetryPolicy policy) {
        return new RetryingChannel<>(delegate, policy);
    }

    @Override
    public Class<T> notificationType() {
        return delegate.notificationType();
    }

    @Override
    public NotificationResult send(T notification) {
        NotificationResult lastFailure = null;
        int maxAttempts = policy.getMaxAttempts();

        for (int attempt = 1; attempt <= maxAttempts; attempt++) {
            if (attempt > 1) {
                sleepQuietly(policy.delayBeforeAttempt(attempt));
                publishRetrying(notification.getId(), attempt, maxAttempts);
            }

            NotificationResult result = delegate.send(notification);
            if (result instanceof NotificationResult.Success) {
                return result;
            }

            lastFailure = result;
            log.warn(
                    "Attempt {}/{} failed for notificationId={} reason={}",
                    attempt,
                    maxAttempts,
                    notification.getId(),
                    result instanceof NotificationResult.Failure f ? f.reason() : result
            );
        }

        return lastFailure;
    }

    private void publishRetrying(String notificationId, int attempt, int maxAttempts) {
        try {
            eventPublisher.accept(new NotificationEvent.NotificationRetrying(
                    notificationId, attempt, maxAttempts, Instant.now()));
        } catch (RuntimeException ex) {
            log.error("Retry event listener failed for notificationId={}", notificationId, ex);
        }
    }

    private void sleepQuietly(java.time.Duration delay) {
        if (delay.isZero() || delay.isNegative()) {
            return;
        }
        try {
            sleeper.sleep(delay.toMillis());
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            log.warn("Retry backoff interrupted");
        }
    }

    @FunctionalInterface
    interface Sleeper {
        void sleep(long millis) throws InterruptedException;
    }
}
