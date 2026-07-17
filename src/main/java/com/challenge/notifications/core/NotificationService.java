package com.challenge.notifications.core;

import com.challenge.notifications.event.NotificationEvent;
import com.challenge.notifications.retry.RetryingChannel;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;

/**
 * Concrete facade that registers channels by notification type and dispatches sends.
 * <p>
 * Prefer depending on {@link NotificationSender} at call sites. Construction stays
 * on this class via {@link #builder()}.
 * Client API is always {@code sender.send(notification)} regardless of channel.
 */
public final class NotificationService implements NotificationSender {

    private static final Logger log = LoggerFactory.getLogger(NotificationService.class);
    private static final int DEFAULT_POOL_SIZE = 4;

    private final Map<Class<? extends Notification>, NotificationChannel<?>> channels;
    private final List<Consumer<NotificationEvent>> listeners;
    private final ExecutorService executor;
    private final boolean ownsExecutor;

    private NotificationService(Builder builder) {
        this.listeners = List.copyOf(builder.listeners);
        this.channels = Map.copyOf(wireChannels(builder.channels));
        if (builder.executor != null) {
            this.executor = builder.executor;
            this.ownsExecutor = false;
        } else {
            this.executor = Executors.newFixedThreadPool(
                    builder.poolSize, namedThreadFactory("notifications-async-"));
            this.ownsExecutor = true;
        }
    }

    public static Builder builder() {
        return new Builder();
    }

    /**
     * Synchronously sends a notification through the registered channel for its type.
     * Returns {@link NotificationResult.Failure} with {@link ErrorCode#CHANNEL_NOT_CONFIGURED}
     * when no channel is registered — does not throw.
     */
    @Override
    public NotificationResult send(Notification notification) {
        Objects.requireNonNull(notification, "notification");

        NotificationChannel<Notification> channel = resolveChannel(notification);
        if (channel == null) {
            NotificationResult.Failure failure = new NotificationResult.Failure(
                    notification.getId(),
                    "none",
                    ErrorCode.CHANNEL_NOT_CONFIGURED,
                    "No channel registered for type " + notification.getClass().getName()
            );
            publish(new NotificationEvent.NotificationFailed(
                    failure.notificationId(), failure.provider(), failure.reason(), Instant.now()));
            return failure;
        }

        try {
            NotificationResult result = channel.send(notification);
            publishOutcome(result);
            return result;
        } catch (RuntimeException ex) {
            log.error("Unexpected error sending notificationId={}", notification.getId(), ex);
            NotificationResult.Failure failure = new NotificationResult.Failure(
                    notification.getId(),
                    "unknown",
                    ErrorCode.UNEXPECTED,
                    ex.getMessage() == null ? ex.getClass().getSimpleName() : ex.getMessage()
            );
            publishOutcome(failure);
            return failure;
        }
    }

    /**
     * Asynchronous send using the service executor.
     */
    @Override
    public CompletableFuture<NotificationResult> sendAsync(Notification notification) {
        return CompletableFuture.supplyAsync(() -> send(notification), executor);
    }

    /**
     * Sends all notifications asynchronously and completes with every result (order preserved).
     */
    @Override
    public CompletableFuture<List<NotificationResult>> sendBatch(List<? extends Notification> notifications) {
        Objects.requireNonNull(notifications, "notifications");
        List<CompletableFuture<NotificationResult>> futures = notifications.stream()
                .map(this::sendAsync)
                .toList();
        return CompletableFuture.allOf(futures.toArray(CompletableFuture[]::new))
                .thenApply(v -> futures.stream().map(CompletableFuture::join).toList());
    }

    /**
     * Shuts down the internal executor when this service owns it.
     */
    @Override
    public void shutdown() {
        if (ownsExecutor) {
            executor.shutdown();
            try {
                if (!executor.awaitTermination(5, TimeUnit.SECONDS)) {
                    executor.shutdownNow();
                }
            } catch (InterruptedException ex) {
                executor.shutdownNow();
                Thread.currentThread().interrupt();
            }
        }
    }

    @Override
    public void close() {
        shutdown();
    }

    @SuppressWarnings("unchecked")
    private NotificationChannel<Notification> resolveChannel(Notification notification) {
        NotificationChannel<?> channel = channels.get(notification.getClass());
        return (NotificationChannel<Notification>) channel;
    }

    private Map<Class<? extends Notification>, NotificationChannel<?>> wireChannels(
            List<NotificationChannel<?>> registered) {
        Map<Class<? extends Notification>, NotificationChannel<?>> map = new HashMap<>();
        for (NotificationChannel<?> channel : registered) {
            NotificationChannel<?> wired = wireEventPublisher(channel);
            Class<? extends Notification> type = wired.notificationType();
            NotificationChannel<?> previous = map.put(type, wired);
            if (previous != null) {
                log.warn("Replacing channel for type {} ({} -> {})",
                        type.getSimpleName(),
                        previous.getClass().getSimpleName(),
                        wired.getClass().getSimpleName());
            }
        }
        return map;
    }

    private NotificationChannel<?> wireEventPublisher(NotificationChannel<?> channel) {
        if (channel instanceof RetryingChannel<?> retrying) {
            return retrying.withEventPublisher(this::publish);
        }
        return channel;
    }

    private void publishOutcome(NotificationResult result) {
        switch (result) {
            case NotificationResult.Success success -> publish(new NotificationEvent.NotificationSent(
                    success.notificationId(), success.provider(), success.timestamp()));
            case NotificationResult.Failure failure -> publish(new NotificationEvent.NotificationFailed(
                    failure.notificationId(), failure.provider(), failure.reason(), Instant.now()));
        }
    }

    private void publish(NotificationEvent event) {
        for (Consumer<NotificationEvent> listener : listeners) {
            try {
                listener.accept(event);
            } catch (RuntimeException ex) {
                log.error("Notification listener threw for event {}", event, ex);
            }
        }
    }

    private static ThreadFactory namedThreadFactory(String prefix) {
        AtomicInteger seq = new AtomicInteger(1);
        return runnable -> {
            Thread thread = new Thread(runnable, prefix + seq.getAndIncrement());
            thread.setDaemon(true);
            return thread;
        };
    }

    public static final class Builder {
        private final List<NotificationChannel<?>> channels = new ArrayList<>();
        private final List<Consumer<NotificationEvent>> listeners = new ArrayList<>();
        private int poolSize = DEFAULT_POOL_SIZE;
        private ExecutorService executor;

        private Builder() {
        }

        public Builder channel(NotificationChannel<? extends Notification> channel) {
            channels.add(Objects.requireNonNull(channel, "channel"));
            return this;
        }

        public Builder listener(Consumer<NotificationEvent> listener) {
            listeners.add(Objects.requireNonNull(listener, "listener"));
            return this;
        }

        public Builder poolSize(int poolSize) {
            if (poolSize < 1) {
                throw new IllegalArgumentException("poolSize must be >= 1");
            }
            this.poolSize = poolSize;
            return this;
        }

        /**
         * Optional external executor. When set, {@link NotificationSender#shutdown()} will not close it.
         */
        public Builder executor(ExecutorService executor) {
            this.executor = Objects.requireNonNull(executor, "executor");
            return this;
        }

        /**
         * Builds the sender. Returned as {@link NotificationSender} so clients depend on the abstraction.
         */
        public NotificationSender build() {
            return new NotificationService(this);
        }
    }
}
