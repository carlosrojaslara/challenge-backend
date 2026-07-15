package com.challenge.notifications.model;

import com.challenge.notifications.core.Notification;
import com.challenge.notifications.exception.InvalidNotificationException;
import lombok.Getter;

import java.util.Objects;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * Immutable SMS notification. Phone numbers must be E.164.
 */
@Getter
public final class SmsNotification implements Notification {

    private static final Pattern E164_PATTERN = Pattern.compile("^\\+[1-9]\\d{1,14}$");

    private final String id;
    private final String phoneNumber;
    private final String message;

    private SmsNotification(Builder builder) {
        this.id = UUID.randomUUID().toString();
        this.phoneNumber = builder.phoneNumber;
        this.message = builder.message;
        validate();
    }

    public static Builder builder() {
        return new Builder();
    }

    private void validate() {
        if (phoneNumber == null || phoneNumber.isBlank()) {
            throw new InvalidNotificationException("phoneNumber is required");
        }
        if (!E164_PATTERN.matcher(phoneNumber).matches()) {
            throw new InvalidNotificationException(
                    "phoneNumber must be E.164 format (e.g. +15551234567): " + phoneNumber);
        }
        if (message == null || message.isBlank()) {
            throw new InvalidNotificationException("message is required");
        }
    }

    public static final class Builder {
        private String phoneNumber;
        private String message;

        private Builder() {
        }

        public Builder phoneNumber(String phoneNumber) {
            this.phoneNumber = phoneNumber;
            return this;
        }

        public Builder message(String message) {
            this.message = message;
            return this;
        }

        public SmsNotification build() {
            return new SmsNotification(this);
        }
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof SmsNotification that)) {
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
        return "SmsNotification{id='%s', phoneNumber='%s'}"
                .formatted(id, phoneNumber);
    }
}
