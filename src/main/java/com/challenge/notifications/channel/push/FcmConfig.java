package com.challenge.notifications.channel.push;

import com.challenge.notifications.exception.InvalidConfigurationException;
import lombok.Getter;

/**
 * Firebase Cloud Messaging configuration.
 * {@code serviceAccountJson} may hold inline JSON or a simulated file path.
 */
@Getter
public final class FcmConfig {

    private final String projectId;
    private final String serviceAccountJson;

    private FcmConfig(Builder builder) {
        this.projectId = builder.projectId;
        this.serviceAccountJson = builder.serviceAccountJson;
        validate();
    }

    public static Builder builder() {
        return new Builder();
    }

    private void validate() {
        if (projectId == null || projectId.isBlank()) {
            throw new InvalidConfigurationException("FCM projectId is required");
        }
        if (serviceAccountJson == null || serviceAccountJson.isBlank()) {
            throw new InvalidConfigurationException("FCM serviceAccountJson is required");
        }
    }

    @Override
    public String toString() {
        return "FcmConfig{projectId='%s', serviceAccountJson='***'}".formatted(projectId);
    }

    public static final class Builder {
        private String projectId;
        private String serviceAccountJson;

        private Builder() {
        }

        public Builder projectId(String projectId) {
            this.projectId = projectId;
            return this;
        }

        public Builder serviceAccountJson(String serviceAccountJson) {
            this.serviceAccountJson = serviceAccountJson;
            return this;
        }

        public FcmConfig build() {
            return new FcmConfig(this);
        }
    }
}
