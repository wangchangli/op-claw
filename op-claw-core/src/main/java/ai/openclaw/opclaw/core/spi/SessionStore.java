package ai.openclaw.opclaw.core.spi;

import ai.openclaw.opclaw.core.model.SessionKey;
import ai.openclaw.opclaw.core.model.SessionTranscript;
import ai.openclaw.opclaw.core.model.TranscriptEntry;
import java.util.List;

public interface SessionStore {
    SessionTranscript load(SessionKey sessionKey);

    void append(SessionKey sessionKey, List<TranscriptEntry> entries);
}