package com.challenge.notifications.channel.push;

import com.challenge.notifications.core.NotificationChannel;
import com.challenge.notifications.model.PushNotification;

import java.util.Objects;

/**
 * Factory methods for push provider channels.
 */
public final class PushChannels {

    private PushChannels() {
    }

    public static NotificationChannel<PushNotification> fcm(FcmConfig config) {
        Objects.requireNonNull(config, "config");
        return new FcmPushChannel(config);
    }
}
