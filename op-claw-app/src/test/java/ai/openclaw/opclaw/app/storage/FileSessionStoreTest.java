package ai.openclaw.opclaw.app.storage;

import static org.assertj.core.api.Assertions.assertThat;

import ai.openclaw.opclaw.core.model.SessionKey;
import ai.openclaw.opclaw.core.model.SessionTranscript;
import ai.openclaw.opclaw.core.model.TranscriptEntry;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;

class FileSessionStoreTest {
    @Test
    void shouldReloadPersistedTranscriptFromFreshStoreInstance() throws Exception {
        Path storageRoot = Files.createTempDirectory("op-claw-session-store");
        SessionKey sessionKey = SessionKey.direct("main", "http-test", "user-001");
        Instant now = Instant.parse("2026-03-29T00:00:00Z");

        FileSessionStore firstStore = new FileSessionStore(storageRoot);
        firstStore.append(
                sessionKey,
                List.of(
                        new TranscriptEntry(TranscriptEntry.Role.USER, "你好", now),
                        new TranscriptEntry(TranscriptEntry.Role.ASSISTANT, "你好，我在。", now.plusSeconds(1))));

        FileSessionStore secondStore = new FileSessionStore(storageRoot);
        SessionTranscript transcript = secondStore.load(sessionKey);

        assertThat(transcript.sessionKey()).isEqualTo(sessionKey);
        assertThat(transcript.entries()).hasSize(2);
        assertThat(transcript.entries().get(0).role()).isEqualTo(TranscriptEntry.Role.USER);
        assertThat(transcript.entries().get(0).content()).isEqualTo("你好");
        assertThat(transcript.entries().get(1).role()).isEqualTo(TranscriptEntry.Role.ASSISTANT);
        assertThat(transcript.entries().get(1).content()).isEqualTo("你好，我在。");
    }
}