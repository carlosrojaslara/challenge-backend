package com.challenge.notifications.model;

import com.challenge.notifications.core.Notification;
import com.challenge.notifications.exception.InvalidNotificationException;
import lombok.Getter;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/**
 * Immutable push notification for mobile device tokens.
 */
@Getter
public final class PushNotification implements Notification {

    private final String id;
    private final String deviceToken;
    private final String title;
    private final String body;
    private final Map<String, String> data;

    private PushNotification(Builder builder) {
        this.id = UUID.randomUUID().toString();
        this.deviceToken = builder.deviceToken;
        this.title = builder.title;
        this.body = builder.body;
        this.data = builder.data == null
                ? Map.of()
                : Collections.unmodifiableMap(new LinkedHashMap<>(builder.data));
        validate();
    }

    public static Builder builder() {
        return new Builder();
    }

    private void validate() {
        if (deviceToken == null || deviceToken.isBlank()) {
            throw new InvalidNotificationException("deviceToken is required and must not be blank");
        }
        if (title == null || title.isBlank()) {
            throw new InvalidNotificationException("title is required");
        }
        if (body == null || body.isBlank()) {
            throw new InvalidNotificationException("body is required");
        }
    }

    public static final class Builder {
        private String deviceToken;
        private String title;
        private String body;
        private Map<String, String> data;

        private Builder() {
        }

        public Builder deviceToken(String deviceToken) {
            this.deviceToken = deviceToken;
            return this;
        }

        public Builder title(String title) {
            this.title = title;
            return this;
        }

        public Builder body(String body) {
            this.body = body;
            return this;
        }

        public Builder data(Map<String, String> data) {
            this.data = data;
            return this;
        }

        public PushNotification build() {
            return new PushNotification(this);
        }
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof PushNotification that)) {
            return false;
        }
        return Objects.equals(id, that.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }

    @Override
    public String toString() {
        return "PushNotification{id='%s', deviceToken='%s', title='%s'}"
                .formatted(id, maskToken(deviceToken), title);
    }

    private static String maskToken(String token) {
        if (token == null || token.length() < 8) {
            return "***";
        }
        return token.substring(0, 4) + "***" + token.substring(token.length() - 4);
    }
}
