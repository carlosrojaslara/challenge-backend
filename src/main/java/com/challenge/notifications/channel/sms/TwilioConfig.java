package com.challenge.notifications.channel.sms;

import com.challenge.notifications.exception.InvalidConfigurationException;
import lombok.Getter;

/**
 * Twilio SMS configuration. Mirrors account SID, auth token, and from number.
 */
@Getter
public final class TwilioConfig {

    private final String accountSid;
    private final String authToken;
    private final String fromNumber;

    private TwilioConfig(Builder builder) {
        this.accountSid = builder.accountSid;
        this.authToken = builder.authToken;
        this.fromNumber = builder.fromNumber;
        validate();
    }

    public static Builder builder() {
        return new Builder();
    }

    private void validate() {
        if (accountSid == null || accountSid.isBlank()) {
            throw new InvalidConfigurationException("Twilio accountSid is required");
        }
        if (authToken == null || authToken.isBlank()) {
            throw new InvalidConfigurationException("Twilio authToken is required");
        }
        if (fromNumber == null || fromNumber.isBlank()) {
            throw new InvalidConfigurationException("Twilio fromNumber is required");
        }
    }

    @Override
    public String toString() {
        return "TwilioConfig{accountSid='%s', authToken='***', fromNumber='%s'}"
                .formatted(mask(accountSid), fromNumber);
    }

    private static String mask(String value) {
        if (value == null || value.length() < 6) {
            return "***";
        }
        return value.substring(0, 4) + "***";
    }

    public static final class Builder {
        private String accountSid;
        private String authToken;
        private String fromNumber;

        private Builder() {
        }

        public Builder accountSid(String accountSid) {
            this.accountSid = accountSid;
            return this;
        }

        public Builder authToken(String authToken) {
            this.authToken = authToken;
            return this;
        }

        public Builder fromNumber(String fromNumber) {
            this.fromNumber = fromNumber;
            return this;
        }

        public TwilioConfig build() {
            return new TwilioConfig(this);
        }
    }
}
