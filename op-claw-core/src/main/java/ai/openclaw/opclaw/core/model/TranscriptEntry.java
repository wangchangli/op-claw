package ai.openclaw.opclaw.core.model;

import com.fasterxml.jackson.annotation.JsonFormat;
import java.time.Instant;
import java.util.Objects;

public record TranscriptEntry(Role role, String content, @JsonFormat(shape = JsonFormat.Shape.STRING) Instant timestamp) {
    public TranscriptEntry {
        Objects.requireNonNull(role, "role must not be null");
        Objects.requireNonNull(content, "content must not be null");
        Objects.requireNonNull(timestamp, "timestamp must not be null");
    }

    public enum Role {
        SYSTEM,
        USER,
        ASSISTANT;

        public String apiValue() {
            return name().toLowerCase();
        }
    }
}