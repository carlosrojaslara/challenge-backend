package com.challenge.notifications.channel.email;

import com.challenge.notifications.exception.InvalidConfigurationException;
import lombok.Getter;

/**
 * Mailgun provider configuration. Requires API key and sending domain.
 */
@Getter
public final class MailgunConfig {

    private final String apiKey;
    private final String domain;

    private MailgunConfig(Builder builder) {
        this.apiKey = builder.apiKey;
        this.domain = builder.domain;
        validate();
    }

    public static Builder builder() {
        return new Builder();
    }

    private void validate() {
        if (apiKey == null || apiKey.isBlank()) {
            throw new InvalidConfigurationException("Mailgun apiKey is required");
        }
        if (domain == null || domain.isBlank()) {
            throw new InvalidConfigurationException("Mailgun domain is required");
        }
    }

    @Override
    public String toString() {
        return "MailgunConfig{apiKey='***', domain='%s'}".formatted(domain);
    }

    public static final class Builder {
        private String apiKey;
        private String domain;

        private Builder() {
        }

        public Builder apiKey(String apiKey) {
            this.apiKey = apiKey;
            return this;
        }

        public Builder domain(String domain) {
            this.domain = domain;
            return this;
        }

        public MailgunConfig build() {
            return new MailgunConfig(this);
        }
    }
}
