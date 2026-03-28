package ai.openclaw.opclaw.app.runtime;

import ai.openclaw.opclaw.core.model.AgentRequest;
import ai.openclaw.opclaw.core.model.AgentResponse;
import ai.openclaw.opclaw.core.model.InboundMessage;
import ai.openclaw.opclaw.core.model.ReplyPayload;
import ai.openclaw.opclaw.core.model.ResolvedRoute;
import ai.openclaw.opclaw.core.model.SessionTranscript;
import ai.openclaw.opclaw.core.model.TranscriptEntry;
import ai.openclaw.opclaw.core.spi.AgentRuntime;
import ai.openclaw.opclaw.core.spi.ModelProvider;
import ai.openclaw.opclaw.core.spi.RouteResolver;
import ai.openclaw.opclaw.core.spi.SessionStore;
import java.time.Instant;
import java.util.List;
import java.util.Map;

public class DefaultAgentRuntime implements AgentRuntime {
    private final RouteResolver routeResolver;
    private final SessionStore sessionStore;
    private final ModelProvider modelProvider;

    public DefaultAgentRuntime(RouteResolver routeResolver, SessionStore sessionStore, ModelProvider modelProvider) {
        this.routeResolver = routeResolver;
        this.sessionStore = sessionStore;
        this.modelProvider = modelProvider;
    }

    @Override
    public ReplyPayload handle(InboundMessage inboundMessage) {
        ResolvedRoute route = routeResolver.resolve(inboundMessage);
        SessionTranscript transcript = sessionStore.load(route.sessionKey());
        AgentRequest request = new AgentRequest(
                route.agentId(),
                route.sessionKey(),
                inboundMessage.text(),
                transcript.entries());
        AgentResponse response = modelProvider.generate(request);

        Instant now = Instant.now();
        sessionStore.append(
                route.sessionKey(),
                List.of(
                        new TranscriptEntry(TranscriptEntry.Role.USER, inboundMessage.text(), now),
                        new TranscriptEntry(TranscriptEntry.Role.ASSISTANT, response.text(), now)));

        return new ReplyPayload(
                response.text(),
                route.sessionKey(),
                Map.of(
                        "agentId", route.agentId(),
                        "matchedBy", route.matchedBy(),
                        "provider", response.provider(),
                        "model", response.model()));
    }
}