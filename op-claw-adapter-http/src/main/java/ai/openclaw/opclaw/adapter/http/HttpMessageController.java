package ai.openclaw.opclaw.adapter.http;

import ai.openclaw.opclaw.core.model.ChatType;
import ai.openclaw.opclaw.core.model.InboundMessage;
import ai.openclaw.opclaw.core.model.ReplyPayload;
import ai.openclaw.opclaw.core.spi.AgentRuntime;
import jakarta.validation.Valid;
import java.time.Instant;
import org.springframework.http.HttpStatus;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@Validated
@RestController
@RequestMapping("/api/messages")
public class HttpMessageController {
    private final AgentRuntime agentRuntime;
    private final HttpChannelProperties properties;

    public HttpMessageController(AgentRuntime agentRuntime, HttpChannelProperties properties) {
        this.agentRuntime = agentRuntime;
        this.properties = properties;
    }

    @PostMapping
    public HttpReplyResponse sendMessage(
            @RequestHeader(value = "X-Op-Claw-Token", required = false) String token,
            @Valid @RequestBody HttpInboundRequest request) {
        if (!properties.isEnabled()) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "HTTP channel is disabled");
        }
        enforceTokenIfConfigured(token);
        InboundMessage inboundMessage = new InboundMessage(
                request.channel() == null || request.channel().isBlank() ? "http-test" : request.channel(),
                request.accountId(),
                ChatType.fromString(request.chatType()),
                request.senderId(),
                request.targetId() == null || request.targetId().isBlank() ? request.senderId() : request.targetId(),
                request.threadId(),
                request.text(),
                request.messageId(),
                Instant.now());
        ReplyPayload payload = agentRuntime.handle(inboundMessage);
        return new HttpReplyResponse(payload.sessionKey().value(), payload.text(), payload.metadata());
    }

    private void enforceTokenIfConfigured(String token) {
        String configuredToken = properties.getToken();
        if (configuredToken == null || configuredToken.isBlank()) {
            return;
        }
        if (!configuredToken.equals(token)) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid X-Op-Claw-Token");
        }
    }
}