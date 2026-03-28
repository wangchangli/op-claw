package ai.openclaw.opclaw.adapter.openai;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties(prefix = "opclaw.models.providers.openai")
public class OpenAiProviderProperties {
    @NotBlank
    private String baseUrl = "https://api.openai.com";
    private String apiKey = "";
    @NotBlank
    private String model = "gpt-4.1-mini";
    @NotNull
    private Duration timeout = Duration.ofSeconds(30);

    public String getBaseUrl() {
        return baseUrl;
    }

    public void setBaseUrl(String baseUrl) {
        this.baseUrl = baseUrl;
    }

    public String getApiKey() {
        return apiKey;
    }

    public void setApiKey(String apiKey) {
        this.apiKey = apiKey;
    }

    public String getModel() {
        return model;
    }

    public void setModel(String model) {
        this.model = model;
    }

    public Duration getTimeout() {
        return timeout;
    }

    public void setTimeout(Duration timeout) {
        this.timeout = timeout;
    }

    public void validate() {
        if (baseUrl == null || baseUrl.isBlank()) {
            throw new IllegalStateException("opclaw.models.providers.openai.base-url must not be blank");
        }
        if (model == null || model.isBlank()) {
            throw new IllegalStateException("opclaw.models.providers.openai.model must not be blank");
        }
        if (timeout == null) {
            throw new IllegalStateException("opclaw.models.providers.openai.timeout must not be null");
        }
    }
}