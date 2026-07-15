package com.challenge.notifications.channel.email;

import com.challenge.notifications.exception.InvalidConfigurationException;
import lombok.Getter;

/**
 * SendGrid provider configuration. Mirrors the real API requirement for an API key
 * used against {@code POST /v3/mail/send}.
 */
@Getter
public final class SendGridConfig {

    private final String apiKey;

    private SendGridConfig(Builder builder) {
        this.apiKey = builder.apiKey;
        validate();
    }

    public static Builder builder() {
        return new Builder();
    }

    private void validate() {
        if (apiKey == null || apiKey.isBlank()) {
            throw new InvalidConfigurationException("SendGrid apiKey is required");
        }
    }

    @Override
    public String toString() {
        return "SendGridConfig{apiKey='***'}";
    }

    public static final class Builder {
        private String apiKey;

        private Builder() {
        }

        public Builder apiKey(String apiKey) {
            this.apiKey = apiKey;
            return this;
        }

        public SendGridConfig build() {
            return new SendGridConfig(this);
        }
    }
}
