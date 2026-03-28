package ai.openclaw.opclaw.core.model;

import java.util.Map;
import java.util.Objects;

public record ReplyPayload(String text, SessionKey sessionKey, Map<String, Object> metadata) {
    public ReplyPayload {
        Objects.requireNonNull(text, "text must not be null");
        Objects.requireNonNull(sessionKey, "sessionKey must not be null");
        metadata = Map.copyOf(Objects.requireNonNull(metadata, "metadata must not be null"));
    }
}