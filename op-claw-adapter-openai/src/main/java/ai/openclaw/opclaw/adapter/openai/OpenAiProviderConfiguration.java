package ai.openclaw.opclaw.adapter.openai;

import ai.openclaw.opclaw.core.spi.ModelProvider;
import java.time.Duration;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.web.reactive.function.client.ExchangeStrategies;
import org.springframework.web.reactive.function.client.WebClient;

@Configuration
@EnableConfigurationProperties(OpenAiProviderProperties.class)
public class OpenAiProviderConfiguration {
    @Bean
    WebClient openAiWebClient(OpenAiProviderProperties properties) {
        properties.validate();
        WebClient.Builder builder = WebClient.builder()
                .baseUrl(properties.getBaseUrl())
                .defaultHeader(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
                .exchangeStrategies(ExchangeStrategies.builder()
                        .codecs(configurer -> configurer.defaultCodecs().maxInMemorySize(2 * 1024 * 1024))
                        .build());

        if (properties.getApiKey() != null && !properties.getApiKey().isBlank()) {
            builder.defaultHeader(HttpHeaders.AUTHORIZATION, "Bearer " + properties.getApiKey());
        }

        Duration timeout = properties.getTimeout();
        if (timeout != null && !timeout.isNegative() && !timeout.isZero()) {
            builder.codecs(configurer -> configurer.defaultCodecs().enableLoggingRequestDetails(false));
        }

        return builder.build();
    }

    @Bean
    OpenAiClient openAiClient(WebClient openAiWebClient) {
        return new OpenAiClient(openAiWebClient);
    }

    @Bean
    ModelProvider openAiCompatibleProvider(OpenAiClient client, OpenAiProviderProperties properties) {
        return new OpenAiCompatibleProvider(client, properties);
    }
}