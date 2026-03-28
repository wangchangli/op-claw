package ai.openclaw.opclaw.app.config;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

import ai.openclaw.opclaw.adapter.openai.OpenAiClient;
import ai.openclaw.opclaw.adapter.openai.OpenAiProviderProperties;
import java.time.Duration;
import org.junit.jupiter.api.Test;

class ConfigurationValidationTest {
    @Test
    void shouldRejectInvalidGatewayPort() {
        OpClawProperties properties = new OpClawProperties();
        properties.getGateway().setPort(0);

        assertThatThrownBy(properties::validate)
                .hasMessageContaining("port");
    }

    @Test
    void shouldRejectBlankOpenAiModel() {
        OpenAiProviderProperties properties = new OpenAiProviderProperties();
        properties.setModel(" ");

        assertThatThrownBy(properties::validate)
                .hasMessageContaining("model");
    }
}