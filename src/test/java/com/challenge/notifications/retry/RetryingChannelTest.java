package com.challenge.notifications.retry;

import com.challenge.notifications.core.ErrorCode;
import com.challenge.notifications.core.NotificationChannel;
import com.challenge.notifications.core.NotificationResult;
import com.challenge.notifications.core.NotificationSender;
import com.challenge.notifications.core.NotificationService;
import com.challenge.notifications.event.NotificationEvent;
import com.challenge.notifications.model.EmailNotification;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;

class RetryingChannelTest {

    @Test
    void retriesUntilSuccessAndPublishesRetryingEvents() {
        AtomicInteger invocations = new AtomicInteger();
        NotificationChannel<EmailNotification> flaky = new NotificationChannel<>() {
            @Override
            public Class<EmailNotification> notificationType() {
                return EmailNotification.class;
            }

            @Override
            public NotificationResult send(EmailNotification notification) {
                int n = invocations.incrementAndGet();
                if (n < 3) {
                    return new NotificationResult.Failure(
                            notification.getId(), "mock", ErrorCode.PROVIDER_ERROR, "fail-" + n);
                }
                return new NotificationResult.Success(notification.getId(), "mock", Instant.now());
            }
        };

        List<NotificationEvent> events = new ArrayList<>();
        try (NotificationSender service = NotificationService.builder()
                .channel(RetryingChannel.wrap(flaky, RetryPolicy.builder()
                        .maxAttempts(3)
                        .initialDelay(Duration.ofMillis(1))
                        .build()))
                .listener(events::add)
                .build()) {

            NotificationResult result = service.send(EmailNotification.builder()
                    .to("user@example.com")
                    .from("noreply@example.com")
                    .subject("retry")
                    .body("body")
                    .build());

            assertThat(invocations.get()).isEqualTo(3);
            assertThat(result).isInstanceOf(NotificationResult.Success.class);
            assertThat(events.stream().filter(e -> e instanceof NotificationEvent.NotificationRetrying))
                    .hasSize(2);
            assertThat(events.stream().filter(e -> e instanceof NotificationEvent.NotificationSent))
                    .hasSize(1);
        }
    }
}
