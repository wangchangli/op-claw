package ai.openclaw.opclaw.core.model;

import java.util.Locale;
import java.util.Objects;

public final class SessionKey {
    private final String value;

    private SessionKey(String value) {
        this.value = Objects.requireNonNull(value, "value must not be null");
    }

    public static SessionKey of(String value) {
        String normalized = Objects.requireNonNull(value, "value must not be null").trim();
        if (normalized.isEmpty()) {
            throw new IllegalArgumentException("session key must not be blank");
        }
        return new SessionKey(normalized);
    }

    public static SessionKey main(String agentId) {
        return new SessionKey("agent:%s:main".formatted(normalizeToken(agentId, "main")));
    }

    public static SessionKey direct(String agentId, String channel, String senderId) {
        return new SessionKey(
                "agent:%s:%s:direct:%s".formatted(
                        normalizeToken(agentId, "main"),
                        normalizeToken(channel, "unknown"),
                        normalizeToken(senderId, "unknown")));
    }

    public static SessionKey group(String agentId, String channel, String targetId) {
        return new SessionKey(
                "agent:%s:%s:group:%s".formatted(
                        normalizeToken(agentId, "main"),
                        normalizeToken(channel, "unknown"),
                        normalizeToken(targetId, "unknown")));
    }

    public String value() {
        return value;
    }

    private static String normalizeToken(String value, String defaultValue) {
        if (value == null || value.isBlank()) {
            return defaultValue;
        }
        return value.trim().toLowerCase(Locale.ROOT);
    }

    @Override
    public String toString() {
        return value;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof SessionKey sessionKey)) {
            return false;
        }
        return value.equals(sessionKey.value);
    }

    @Override
    public int hashCode() {
        return value.hashCode();
    }
}