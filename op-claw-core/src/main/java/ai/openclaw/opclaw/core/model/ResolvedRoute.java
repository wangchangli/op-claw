package ai.openclaw.opclaw.core.model;

import java.util.Objects;

public record ResolvedRoute(String agentId, SessionKey sessionKey, SessionKey mainSessionKey, String matchedBy) {
    public ResolvedRoute {
        Objects.requireNonNull(agentId, "agentId must not be null");
        Objects.requireNonNull(sessionKey, "sessionKey must not be null");
        Objects.requireNonNull(mainSessionKey, "mainSessionKey must not be null");
        Objects.requireNonNull(matchedBy, "matchedBy must not be null");
    }
}