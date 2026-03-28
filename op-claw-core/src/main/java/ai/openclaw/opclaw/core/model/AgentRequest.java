package ai.openclaw.opclaw.core.model;

import java.util.List;
import java.util.Objects;

public record AgentRequest(String agentId, SessionKey sessionKey, String userMessage, List<TranscriptEntry> history) {
    public AgentRequest {
        Objects.requireNonNull(agentId, "agentId must not be null");
        Objects.requireNonNull(sessionKey, "sessionKey must not be null");
        Objects.requireNonNull(userMessage, "userMessage must not be null");
        history = List.copyOf(Objects.requireNonNull(history, "history must not be null"));
    }
}