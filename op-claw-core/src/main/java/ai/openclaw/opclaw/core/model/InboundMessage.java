package ai.openclaw.opclaw.core.model;

import java.time.Instant;
import java.util.Objects;

public record InboundMessage(
        String channel,
        String accountId,
        ChatType chatType,
        String senderId,
        String targetId,
        String threadId,
        String text,
        String messageId,
        Instant receivedAt) {

    public InboundMessage {
        Objects.requireNonNull(channel, "channel must not be null");
        Objects.requireNonNull(chatType, "chatType must not be null");
        Objects.requireNonNull(senderId, "senderId must not be null");
        Objects.requireNonNull(text, "text must not be null");
        Objects.requireNonNull(receivedAt, "receivedAt must not be null");
    }
}