package ai.openclaw.opclaw.core.model;

import java.util.Objects;

public record AgentResponse(String text, String provider, String model) {
    public AgentResponse {
        Objects.requireNonNull(text, "text must not be null");
        Objects.requireNonNull(provider, "provider must not be null");
        Objects.requireNonNull(model, "model must not be null");
    }
}