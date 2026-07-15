package com.challenge.notifications.retry;

import com.challenge.notifications.exception.InvalidConfigurationException;
import lombok.Getter;

import java.time.Duration;
import java.util.Objects;

/**
 * Exponential backoff retry policy for {@link RetryingChannel}.
 */
@Getter
public final class RetryPolicy {

    private final int maxAttempts;
    private final Duration initialDelay;
    private final double multiplier;

    private RetryPolicy(Builder builder) {
        this.maxAttempts = builder.maxAttempts;
        this.initialDelay = builder.initialDelay;
        this.multiplier = builder.multiplier;
        validate();
    }

    public static Builder builder() {
        return new Builder();
    }

    /**
     * Delay before the next attempt after {@code failedAttempt} (1-based).
     */
    public Duration delayBeforeAttempt(int nextAttempt) {
        if (nextAttempt <= 1) {
            return Duration.ZERO;
        }
        double factor = Math.pow(multiplier, nextAttempt - 2);
        long millis = Math.round(initialDelay.toMillis() * factor);
        return Duration.ofMillis(Math.max(0, millis));
    }

    private void validate() {
        if (maxAttempts < 1) {
            throw new InvalidConfigurationException("maxAttempts must be >= 1");
        }
        if (initialDelay == null || initialDelay.isNegative()) {
            throw new InvalidConfigurationException("initialDelay must be non-negative");
        }
        if (multiplier < 1.0) {
            throw new InvalidConfigurationException("multiplier must be >= 1.0");
        }
    }

    public static final class Builder {
        private int maxAttempts = 3;
        private Duration initialDelay = Duration.ofMillis(100);
        private double multiplier = 2.0;

        private Builder() {
        }

        public Builder maxAttempts(int maxAttempts) {
            this.maxAttempts = maxAttempts;
            return this;
        }

        public Builder initialDelay(Duration initialDelay) {
            this.initialDelay = initialDelay;
            return this;
        }

        public Builder multiplier(double multiplier) {
            this.multiplier = multiplier;
            return this;
        }

        public RetryPolicy build() {
            return new RetryPolicy(this);
        }
    }

    @Override
    public String toString() {
        return "RetryPolicy{maxAttempts=%d, initialDelay=%s, multiplier=%s}"
                .formatted(maxAttempts, initialDelay, multiplier);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof RetryPolicy that)) {
            return false;
        }
        return maxAttempts == that.maxAttempts
                && Double.compare(that.multiplier, multiplier) == 0
                && Objects.equals(initialDelay, that.initialDelay);
    }

    @Override
    public int hashCode() {
        return Objects.hash(maxAttempts, initialDelay, multiplier);
    }
}
