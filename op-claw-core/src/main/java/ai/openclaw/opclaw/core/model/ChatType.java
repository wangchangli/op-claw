package ai.openclaw.opclaw.core.model;

public enum ChatType {
    DIRECT,
    GROUP;

    public static ChatType fromString(String value) {
        if (value == null || value.isBlank()) {
            return DIRECT;
        }
        return ChatType.valueOf(value.trim().toUpperCase());
    }
}