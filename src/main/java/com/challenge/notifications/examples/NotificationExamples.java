package com.challenge.notifications.examples;

import com.challenge.notifications.channel.email.EmailChannels;
import com.challenge.notifications.channel.email.MailgunConfig;
import com.challenge.notifications.channel.email.SendGridConfig;
import com.challenge.notifications.channel.push.FcmConfig;
import com.challenge.notifications.channel.push.PushChannels;
import com.challenge.notifications.channel.sms.SmsChannels;
import com.challenge.notifications.channel.sms.TwilioConfig;
import com.challenge.notifications.core.NotificationResult;
import com.challenge.notifications.core.NotificationSender;
import com.challenge.notifications.core.NotificationService;
import com.challenge.notifications.event.NotificationEvent;
import com.challenge.notifications.model.EmailNotification;
import com.challenge.notifications.model.PushNotification;
import com.challenge.notifications.model.SmsNotification;
import com.challenge.notifications.retry.RetryPolicy;
import com.challenge.notifications.retry.RetryingChannel;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Runnable demonstration of the notifications library (not part of the core API).
 */
public final class NotificationExamples {

    private static final Logger log = LoggerFactory.getLogger(NotificationExamples.class);

    private NotificationExamples() {
    }

    public static void main(String[] args) throws Exception {
        log.info("=== 1) Send across email, SMS, and push ===");
        demoThreeChannels();

        log.info("=== 2) Swap email provider (SendGrid -> Mailgun) ===");
        demoProviderSwap();

        log.info("=== 3) Failure with retry ===");
        demoRetry();

        log.info("=== 4) Async batch send with events ===");
        demoAsyncBatch();
    }

    private static void demoThreeChannels() {
        try (NotificationSender service = NotificationService.builder()
                .channel(EmailChannels.sendGrid(SendGridConfig.builder()
                        .apiKey("SG.demo-key")
                        .build()))
                .channel(SmsChannels.twilio(TwilioConfig.builder()
                        .accountSid("ACxxxxxxxx")
                        .authToken("twilio-token")
                        .fromNumber("+15550001111")
                        .build()))
                .channel(PushChannels.fcm(FcmConfig.builder()
                        .projectId("demo-project")
                        .serviceAccountJson("/secrets/fcm-sa.json")
                        .build()))
                .listener(NotificationExamples::logEvent)
                .build()) {

            NotificationResult email = service.send(EmailNotification.builder()
                    .to("user@example.com")
                    .from("noreply@example.com")
                    .subject("Welcome")
                    .body("Hello from the library")
                    .build());
            log.info("Email result: {}", email);

            NotificationResult sms = service.send(SmsNotification.builder()
                    .phoneNumber("+15551234567")
                    .message("Your code is 123456")
                    .build());
            log.info("SMS result: {}", sms);

            NotificationResult push = service.send(PushNotification.builder()
                    .deviceToken("device-token-abc12345")
                    .title("Ping")
                    .body("You have a new message")
                    .data(Map.of("threadId", "42"))
                    .build());
            log.info("Push result: {}", push);
        }
    }

    private static void demoProviderSwap() {
        EmailNotification notification = EmailNotification.builder()
                .to("user@example.com")
                .from("noreply@example.com")
                .subject("Provider swap")
                .body("Same message, different provider")
                .build();

        try (NotificationSender sendGridService = NotificationService.builder()
                .channel(EmailChannels.sendGrid(SendGridConfig.builder().apiKey("SG.key").build()))
                .build()) {
            log.info("SendGrid: {}", sendGridService.send(notification));
        }

        try (NotificationSender mailgunService = NotificationService.builder()
                .channel(EmailChannels.mailgun(MailgunConfig.builder()
                        .apiKey("key-mailgun")
                        .domain("mg.example.com")
                        .build()))
                .build()) {
            log.info("Mailgun: {}", mailgunService.send(notification));
        }
    }

    private static void demoRetry() {
        AtomicInteger attempts = new AtomicInteger();
        var flaky = new com.challenge.notifications.core.NotificationChannel<EmailNotification>() {
            @Override
            public Class<EmailNotification> notificationType() {
                return EmailNotification.class;
            }

            @Override
            public NotificationResult send(EmailNotification notification) {
                int n = attempts.incrementAndGet();
                if (n < 3) {
                    return new NotificationResult.Failure(
                            notification.getId(),
                            "flaky",
                            com.challenge.notifications.core.ErrorCode.PROVIDER_ERROR,
                            "simulated failure #" + n);
                }
                return new NotificationResult.Success(
                        notification.getId(), "flaky", java.time.Instant.now());
            }
        };

        try (NotificationSender service = NotificationService.builder()
                .channel(RetryingChannel.wrap(flaky, RetryPolicy.builder()
                        .maxAttempts(3)
                        .initialDelay(Duration.ofMillis(50))
                        .build()))
                .listener(NotificationExamples::logEvent)
                .build()) {

            NotificationResult result = service.send(EmailNotification.builder()
                    .to("retry@example.com")
                    .from("noreply@example.com")
                    .subject("Retry demo")
                    .body("Should succeed on 3rd attempt")
                    .build());
            log.info("Retry final result after {} attempts: {}", attempts.get(), result);
        }
    }

    private static void demoAsyncBatch() throws Exception {
        try (NotificationSender service = NotificationService.builder()
                .channel(EmailChannels.sendGrid(SendGridConfig.builder().apiKey("SG.batch").build()))
                .channel(SmsChannels.twilio(TwilioConfig.builder()
                        .accountSid("ACbatch")
                        .authToken("token")
                        .fromNumber("+15550002222")
                        .build()))
                .listener(NotificationExamples::logEvent)
                .poolSize(2)
                .build()) {

            List<NotificationResult> results = service.sendBatch(List.of(
                    EmailNotification.builder()
                            .to("a@example.com")
                            .from("noreply@example.com")
                            .subject("Batch A")
                            .body("A")
                            .build(),
                    SmsNotification.builder()
                            .phoneNumber("+15557654321")
                            .message("Batch SMS")
                            .build(),
                    EmailNotification.builder()
                            .to("b@example.com")
                            .from("noreply@example.com")
                            .subject("Batch B")
                            .body("B")
                            .build()
            )).get();

            results.forEach(r -> log.info("Batch item: {}", r));
        }
    }

    private static void logEvent(NotificationEvent event) {
        switch (event) {
            case NotificationEvent.NotificationSent sent ->
                    log.info("EVENT Sent id={} provider={}", sent.notificationId(), sent.provider());
            case NotificationEvent.NotificationFailed failed ->
                    log.info("EVENT Failed id={} reason={}", failed.notificationId(), failed.reason());
            case NotificationEvent.NotificationRetrying retrying ->
                    log.info("EVENT Retrying id={} attempt={}/{}",
                            retrying.notificationId(), retrying.attempt(), retrying.maxAttempts());
        }
    }
}
