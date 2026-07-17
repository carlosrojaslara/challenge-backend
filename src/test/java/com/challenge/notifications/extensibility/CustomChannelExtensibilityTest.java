package com.challenge.notifications.extensibility;

import com.challenge.notifications.core.Notification;
import com.challenge.notifications.core.NotificationChannel;
import com.challenge.notifications.core.NotificationResult;
import com.challenge.notifications.core.NotificationSender;
import com.challenge.notifications.core.NotificationService;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Live Open/Closed proof: custom type + channel defined outside the library core.
 */
class CustomChannelExtensibilityTest {

    @Test
    void customSlackTypeWorksWhenRegistered() {
        try (NotificationSender service = NotificationService.builder()
                .channel(new FakeSlackChannel())
                .build()) {

            FakeSlackNotification notification = new FakeSlackNotification("#general", "hello");
            NotificationResult result = service.send(notification);

            assertThat(result).isInstanceOf(NotificationResult.Success.class);
            assertThat(result.provider()).isEqualTo("fake-slack");
            assertThat(result.notificationId()).isEqualTo(notification.getId());
        }
    }

    static final class FakeSlackNotification implements Notification {
        private final String id = UUID.randomUUID().toString();
        private final String channel;
        private final String text;

        FakeSlackNotification(String channel, String text) {
            this.channel = channel;
            this.text = text;
        }

        @Override
        public String getId() {
            return id;
        }

        String getChannel() {
            return channel;
        }

        String getText() {
            return text;
        }
    }

    static final class FakeSlackChannel implements NotificationChannel<FakeSlackNotification> {
        @Override
        public Class<FakeSlackNotification> notificationType() {
            return FakeSlackNotification.class;
        }

        @Override
        public NotificationResult send(FakeSlackNotification notification) {
            return new NotificationResult.Success(notification.getId(), "fake-slack", Instant.now());
        }
    }
}
