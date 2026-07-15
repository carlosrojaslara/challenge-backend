package com.challenge.notifications.core;

import com.challenge.notifications.channel.email.EmailChannels;
import com.challenge.notifications.channel.email.SendGridConfig;
import com.challenge.notifications.event.NotificationEvent;
import com.challenge.notifications.model.EmailNotification;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.assertj.core.api.Assertions.assertThat;

class AsyncAndEventsTest {

    @Test
    void sendAsyncCompletesFuture() throws Exception {
        try (NotificationService service = NotificationService.builder()
                .channel(EmailChannels.sendGrid(SendGridConfig.builder().apiKey("SG.key").build()))
                .build()) {

            NotificationResult result = service.sendAsync(EmailNotification.builder()
                            .to("user@example.com")
                            .from("noreply@example.com")
                            .subject("async")
                            .body("body")
                            .build())
                    .get(2, TimeUnit.SECONDS);

            assertThat(result).isInstanceOf(NotificationResult.Success.class);
        }
    }

    @Test
    void sendBatchReturnsAllResults() throws Exception {
        try (NotificationService service = NotificationService.builder()
                .channel(EmailChannels.sendGrid(SendGridConfig.builder().apiKey("SG.key").build()))
                .poolSize(2)
                .build()) {

            List<NotificationResult> results = service.sendBatch(List.of(
                    email("a@example.com"),
                    email("b@example.com"),
                    email("c@example.com")
            )).get(3, TimeUnit.SECONDS);

            assertThat(results).hasSize(3);
            assertThat(results).allMatch(r -> r instanceof NotificationResult.Success);
        }
    }

    @Test
    void listenerReceivesSentOnSuccess() {
        List<NotificationEvent> events = new ArrayList<>();
        try (NotificationService service = NotificationService.builder()
                .channel(EmailChannels.sendGrid(SendGridConfig.builder().apiKey("SG.key").build()))
                .listener(events::add)
                .build()) {

            service.send(email("user@example.com"));

            assertThat(events).hasSize(1);
            assertThat(events.getFirst()).isInstanceOf(NotificationEvent.NotificationSent.class);
        }
    }

    @Test
    void listenerReceivesFailedOnDefinitiveFailure() {
        List<NotificationEvent> events = new ArrayList<>();
        NotificationChannel<EmailNotification> failing = new NotificationChannel<>() {
            @Override
            public Class<EmailNotification> notificationType() {
                return EmailNotification.class;
            }

            @Override
            public NotificationResult send(EmailNotification notification) {
                return new NotificationResult.Failure(
                        notification.getId(), "mock", ErrorCode.PROVIDER_ERROR, "boom");
            }
        };

        try (NotificationService service = NotificationService.builder()
                .channel(failing)
                .listener(events::add)
                .build()) {

            NotificationResult result = service.send(email("user@example.com"));

            assertThat(result).isInstanceOf(NotificationResult.Failure.class);
            assertThat(events).hasSize(1);
            assertThat(events.getFirst()).isInstanceOf(NotificationEvent.NotificationFailed.class);
        }
    }

    @Test
    void throwingListenerDoesNotBreakSend() {
        AtomicBoolean secondListenerCalled = new AtomicBoolean(false);
        try (NotificationService service = NotificationService.builder()
                .channel(EmailChannels.sendGrid(SendGridConfig.builder().apiKey("SG.key").build()))
                .listener(event -> {
                    throw new IllegalStateException("listener boom");
                })
                .listener(event -> secondListenerCalled.set(true))
                .build()) {

            NotificationResult result = service.send(email("user@example.com"));

            assertThat(result).isInstanceOf(NotificationResult.Success.class);
            assertThat(secondListenerCalled).isTrue();
        }
    }

    private static EmailNotification email(String to) {
        return EmailNotification.builder()
                .to(to)
                .from("noreply@example.com")
                .subject("s")
                .body("b")
                .build();
    }
}
