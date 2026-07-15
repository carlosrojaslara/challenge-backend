package com.challenge.notifications.core;

import com.challenge.notifications.channel.email.EmailChannels;
import com.challenge.notifications.channel.email.MailgunConfig;
import com.challenge.notifications.channel.email.SendGridConfig;
import com.challenge.notifications.model.EmailNotification;
import com.challenge.notifications.model.SmsNotification;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class NotificationServiceTest {

    @Test
    void dispatchesToRegisteredEmailChannel() {
        try (NotificationService service = NotificationService.builder()
                .channel(EmailChannels.sendGrid(SendGridConfig.builder().apiKey("SG.key").build()))
                .build()) {

            NotificationResult result = service.send(EmailNotification.builder()
                    .to("user@example.com")
                    .from("noreply@example.com")
                    .subject("Hi")
                    .body("Hello")
                    .build());

            assertThat(result).isInstanceOf(NotificationResult.Success.class);
            assertThat(result.provider()).isEqualTo("sendgrid");
        }
    }

    @Test
    void returnsChannelNotConfiguredWhenTypeMissing() {
        try (NotificationService service = NotificationService.builder()
                .channel(EmailChannels.sendGrid(SendGridConfig.builder().apiKey("SG.key").build()))
                .build()) {

            NotificationResult result = service.send(SmsNotification.builder()
                    .phoneNumber("+15551234567")
                    .message("hi")
                    .build());

            assertThat(result).isInstanceOf(NotificationResult.Failure.class);
            NotificationResult.Failure failure = (NotificationResult.Failure) result;
            assertThat(failure.code()).isEqualTo(ErrorCode.CHANNEL_NOT_CONFIGURED);
        }
    }

    @Test
    void sameClientWorksWithSendGridAndMailgun() {
        EmailNotification notification = EmailNotification.builder()
                .to("user@example.com")
                .from("noreply@example.com")
                .subject("Swap")
                .body("body")
                .build();

        try (NotificationService sendGrid = NotificationService.builder()
                .channel(EmailChannels.sendGrid(SendGridConfig.builder().apiKey("SG.key").build()))
                .build();
             NotificationService mailgun = NotificationService.builder()
                     .channel(EmailChannels.mailgun(MailgunConfig.builder()
                             .apiKey("mg-key")
                             .domain("mg.example.com")
                             .build()))
                     .build()) {

            NotificationResult sg = sendGrid.send(notification);
            NotificationResult mg = mailgun.send(notification);

            assertThat(sg).isInstanceOf(NotificationResult.Success.class);
            assertThat(mg).isInstanceOf(NotificationResult.Success.class);
            assertThat(sg.provider()).isEqualTo("sendgrid");
            assertThat(mg.provider()).isEqualTo("mailgun");
        }
    }
}
