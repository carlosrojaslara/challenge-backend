package com.challenge.notifications.channel.sms;

import com.challenge.notifications.core.NotificationChannel;
import com.challenge.notifications.model.SmsNotification;

import java.util.Objects;

/**
 * Factory methods for SMS provider channels.
 */
public final class SmsChannels {

    private SmsChannels() {
    }

    public static NotificationChannel<SmsNotification> twilio(TwilioConfig config) {
        Objects.requireNonNull(config, "config");
        return new TwilioSmsChannel(config);
    }
}
