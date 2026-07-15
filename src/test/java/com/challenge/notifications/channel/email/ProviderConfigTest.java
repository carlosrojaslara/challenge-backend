package com.challenge.notifications.channel.email;

import com.challenge.notifications.exception.InvalidConfigurationException;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ProviderConfigTest {

    @Test
    void sendGridRequiresApiKey() {
        assertThatThrownBy(() -> SendGridConfig.builder().build())
                .isInstanceOf(InvalidConfigurationException.class)
                .hasMessageContaining("apiKey");
    }

    @Test
    void sendGridMasksSecretInToString() {
        SendGridConfig config = SendGridConfig.builder().apiKey("SG.super-secret").build();
        assertThat(config.toString()).doesNotContain("super-secret").contains("***");
    }

    @Test
    void mailgunRequiresDomain() {
        assertThatThrownBy(() -> MailgunConfig.builder().apiKey("key").build())
                .isInstanceOf(InvalidConfigurationException.class)
                .hasMessageContaining("domain");
    }
}
