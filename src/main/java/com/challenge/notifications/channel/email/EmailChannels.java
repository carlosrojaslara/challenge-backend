package com.challenge.notifications.channel.email;

import com.challenge.notifications.core.NotificationChannel;
import com.challenge.notifications.model.EmailNotification;

import java.util.Objects;

/**
 * Factory methods for email provider channels.
 */
public final class EmailChannels {

    private EmailChannels() {
    }

    public static NotificationChannel<EmailNotification> sendGrid(SendGridConfig config) {
        Objects.requireNonNull(config, "config");
        return new SendGridEmailChannel(config);
    }

    public static NotificationChannel<EmailNotification> mailgun(MailgunConfig config) {
        Objects.requireNonNull(config, "config");
        return new MailgunEmailChannel(config);
    }
}
