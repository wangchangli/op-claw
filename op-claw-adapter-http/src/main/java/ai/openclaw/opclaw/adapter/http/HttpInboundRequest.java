package ai.openclaw.opclaw.adapter.http;

import jakarta.validation.constraints.NotBlank;

public record HttpInboundRequest(
        String channel,
        String accountId,
        String chatType,
        @NotBlank String senderId,
        String targetId,
        String threadId,
        @NotBlank String text,
        String messageId) {
}