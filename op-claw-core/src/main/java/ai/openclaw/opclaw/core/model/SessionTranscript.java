package ai.openclaw.opclaw.core.model;

import java.util.List;
import java.util.Objects;

public record SessionTranscript(SessionKey sessionKey, List<TranscriptEntry> entries) {
    public SessionTranscript {
        Objects.requireNonNull(sessionKey, "sessionKey must not be null");
        entries = List.copyOf(Objects.requireNonNull(entries, "entries must not be null"));
    }
}