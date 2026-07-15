package com.challenge.notifications.model;

import com.challenge.notifications.exception.InvalidNotificationException;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class NotificationBuildersTest {

    @Test
    void emailBuilderCreatesValidNotificationWithId() {
        EmailNotification notification = EmailNotification.builder()
                .to("user@example.com")
                .from("noreply@example.com")
                .subject("Hi")
                .body("Hello")
                .htmlBody("<p>Hello</p>")
                .build();

        assertThat(notification.getId()).isNotBlank();
        assertThat(notification.getTo()).isEqualTo("user@example.com");
        assertThat(notification.getHtmlBody()).isEqualTo("<p>Hello</p>");
    }

    @Test
    void emailBuilderRejectsMalformedEmail() {
        assertThatThrownBy(() -> EmailNotification.builder()
                .to("not-an-email")
                .from("noreply@example.com")
                .subject("Hi")
                .body("Hello")
                .build())
                .isInstanceOf(InvalidNotificationException.class)
                .hasMessageContaining("valid email");
    }

    @Test
    void emailBuilderRejectsMissingSubject() {
        assertThatThrownBy(() -> EmailNotification.builder()
                .to("user@example.com")
                .from("noreply@example.com")
                .body("Hello")
                .build())
                .isInstanceOf(InvalidNotificationException.class)
                .hasMessageContaining("subject");
    }

    @Test
    void smsBuilderRequiresE164() {
        assertThatThrownBy(() -> SmsNotification.builder()
                .phoneNumber("555-1234")
                .message("hi")
                .build())
                .isInstanceOf(InvalidNotificationException.class)
                .hasMessageContaining("E.164");
    }

    @Test
    void smsBuilderAcceptsE164() {
        SmsNotification sms = SmsNotification.builder()
                .phoneNumber("+15551234567")
                .message("code")
                .build();
        assertThat(sms.getId()).isNotBlank();
        assertThat(sms.getPhoneNumber()).startsWith("+");
    }

    @Test
    void pushBuilderRejectsBlankDeviceToken() {
        assertThatThrownBy(() -> PushNotification.builder()
                .deviceToken("  ")
                .title("t")
                .body("b")
                .build())
                .isInstanceOf(InvalidNotificationException.class)
                .hasMessageContaining("deviceToken");
    }

    @Test
    void pushBuilderCopiesDataMap() {
        PushNotification push = PushNotification.builder()
                .deviceToken("token-12345678")
                .title("Title")
                .body("Body")
                .data(Map.of("k", "v"))
                .build();
        assertThat(push.getData()).containsEntry("k", "v");
    }
}
