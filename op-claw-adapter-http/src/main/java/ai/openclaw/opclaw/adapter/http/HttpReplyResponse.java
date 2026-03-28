package ai.openclaw.opclaw.adapter.http;

import java.util.Map;

public record HttpReplyResponse(String sessionKey, String reply, Map<String, Object> metadata) {
}