package com.challenge.notifications.model;

import com.challenge.notifications.core.Notification;
import com.challenge.notifications.exception.InvalidNotificationException;
import lombok.Getter;

import java.util.Objects;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * Immutable email notification. Carries only email-channel fields.
 */
@Getter
public final class EmailNotification implements Notification {

    private static final Pattern EMAIL_PATTERN = Pattern.compile(
            "^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$"
    );

    private final String id;
    private final String to;
    private final String from;
    private final String subject;
    private final String body;
    private final String htmlBody;

    private EmailNotification(Builder builder) {
        this.id = UUID.randomUUID().toString();
        this.to = builder.to;
        this.from = builder.from;
        this.subject = builder.subject;
        this.body = builder.body;
        this.htmlBody = builder.htmlBody;
        validate();
    }

    public static Builder builder() {
        return new Builder();
    }

    private void validate() {
        requireNonBlank(to, "to");
        requireNonBlank(from, "from");
        requireNonBlank(subject, "subject");
        requireNonBlank(body, "body");
        if (!EMAIL_PATTERN.matcher(to).matches()) {
            throw new InvalidNotificationException("to must be a valid email address: " + to);
        }
        if (!EMAIL_PATTERN.matcher(from).matches()) {
            throw new InvalidNotificationException("from must be a valid email address: " + from);
        }
    }

    private static void requireNonBlank(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new InvalidNotificationException(field + " is required");
        }
    }

    public static final class Builder {
        private String to;
        private String from;
        private String subject;
        private String body;
        private String htmlBody;

        private Builder() {
        }

        public Builder to(String to) {
            this.to = to;
            return this;
        }

        public Builder from(String from) {
            this.from = from;
            return this;
        }

        public Builder subject(String subject) {
            this.subject = subject;
            return this;
        }

        public Builder body(String body) {
            this.body = body;
            return this;
        }

        public Builder htmlBody(String htmlBody) {
            this.htmlBody = htmlBody;
            return this;
        }

        public EmailNotification build() {
            return new EmailNotification(this);
        }
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof EmailNotification that)) {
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
        return "EmailNotification{id='%s', to='%s', from='%s', subject='%s'}"
                .formatted(id, to, from, subject);
    }
}
