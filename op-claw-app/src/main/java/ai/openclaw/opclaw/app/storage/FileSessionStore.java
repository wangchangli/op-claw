package ai.openclaw.opclaw.app.storage;

import ai.openclaw.opclaw.core.model.SessionKey;
import ai.openclaw.opclaw.core.model.SessionTranscript;
import ai.openclaw.opclaw.core.model.TranscriptEntry;
import ai.openclaw.opclaw.core.spi.SessionStore;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;

public class FileSessionStore implements SessionStore {
    private final Path sessionsDir;
    private final ObjectMapper objectMapper;

    public FileSessionStore(Path rootDir) {
        this.sessionsDir = rootDir.resolve("sessions");
        this.objectMapper = new ObjectMapper()
                .registerModule(new JavaTimeModule())
                .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
        try {
            Files.createDirectories(sessionsDir);
        } catch (IOException e) {
            throw new UncheckedIOException("Failed to create sessions directory", e);
        }
    }

    @Override
    public SessionTranscript load(SessionKey sessionKey) {
        Path transcriptFile = resolveTranscriptFile(sessionKey);
        if (!Files.exists(transcriptFile)) {
            return new SessionTranscript(sessionKey, List.of());
        }

        List<TranscriptEntry> entries = new ArrayList<>();
        try {
            for (String line : Files.readAllLines(transcriptFile, StandardCharsets.UTF_8)) {
                if (line.isBlank()) {
                    continue;
                }
                entries.add(objectMapper.readValue(line, TranscriptEntry.class));
            }
        } catch (IOException e) {
            throw new UncheckedIOException("Failed to load transcript for session " + sessionKey, e);
        }

        return new SessionTranscript(sessionKey, entries);
    }

    @Override
    public void append(SessionKey sessionKey, List<TranscriptEntry> entries) {
        Path transcriptFile = resolveTranscriptFile(sessionKey);
        try {
            Files.createDirectories(transcriptFile.getParent());
            for (TranscriptEntry entry : entries) {
                String line = objectMapper.writeValueAsString(entry) + System.lineSeparator();
                Files.writeString(
                        transcriptFile,
                        line,
                        StandardCharsets.UTF_8,
                        StandardOpenOption.CREATE,
                        StandardOpenOption.APPEND);
            }
        } catch (IOException e) {
            throw new UncheckedIOException("Failed to append transcript for session " + sessionKey, e);
        }
    }

    private Path resolveTranscriptFile(SessionKey sessionKey) {
        return sessionsDir.resolve(hashSessionKey(sessionKey.value()) + ".jsonl");
    }

    private String hashSessionKey(String value) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 is required", e);
        }
    }
}