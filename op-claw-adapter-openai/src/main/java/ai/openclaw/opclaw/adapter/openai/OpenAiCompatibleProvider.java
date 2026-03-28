package ai.openclaw.opclaw.adapter.openai;

import ai.openclaw.opclaw.core.model.AgentRequest;
import ai.openclaw.opclaw.core.model.AgentResponse;
import ai.openclaw.opclaw.core.model.TranscriptEntry;
import ai.openclaw.opclaw.core.spi.ModelProvider;
import java.util.ArrayList;
import java.util.List;

public class OpenAiCompatibleProvider implements ModelProvider {
    private final OpenAiClient client;
    private final OpenAiProviderProperties properties;

    public OpenAiCompatibleProvider(OpenAiClient client, OpenAiProviderProperties properties) {
        this.client = client;
        this.properties = properties;
    }

    @Override
    public String id() {
        return "openai";
    }

    @Override
    public AgentResponse generate(AgentRequest request) {
        List<OpenAiChatRequest.Message> messages = new ArrayList<>();
        for (TranscriptEntry entry : request.history()) {
            messages.add(new OpenAiChatRequest.Message(entry.role().apiValue(), entry.content()));
        }
        messages.add(new OpenAiChatRequest.Message("user", request.userMessage()));

        OpenAiChatResponse response = client.createChatCompletion(new OpenAiChatRequest(properties.getModel(), messages));
        if (response == null || response.choices() == null || response.choices().isEmpty()) {
            throw new IllegalStateException("OpenAI-compatible provider returned no choices");
        }
        OpenAiChatResponse.Message message = response.choices().get(0).message();
        if (message == null || message.content() == null || message.content().isBlank()) {
            throw new IllegalStateException("OpenAI-compatible provider returned an empty message");
        }

        return new AgentResponse(message.content(), id(), properties.getModel());
    }
}