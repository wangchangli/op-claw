package ai.openclaw.opclaw.app.web;

import ai.openclaw.opclaw.adapter.openai.OpenAiProviderProperties;
import ai.openclaw.opclaw.app.config.OpClawProperties;
import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/health")
public class HealthController {
    private final OpClawProperties properties;
    private final OpenAiProviderProperties openAiProviderProperties;

    public HealthController(OpClawProperties properties, OpenAiProviderProperties openAiProviderProperties) {
        this.properties = properties;
        this.openAiProviderProperties = openAiProviderProperties;
    }

    @GetMapping
    public HealthResponse health() {
        return new HealthResponse(
                "ok",
                Map.of(
                        "defaultAgentId", properties.getAgents().getDefaultAgentId(),
                        "gatewayPort", properties.getGateway().getPort(),
                        "httpChannelEnabled", properties.getChannels().getHttp().isEnabled(),
                        "openAiBaseUrl", openAiProviderProperties.getBaseUrl(),
                        "openAiModel", openAiProviderProperties.getModel(),
                        "storageRootDir", properties.getStorage().getRootDir().toString()));
    }
}