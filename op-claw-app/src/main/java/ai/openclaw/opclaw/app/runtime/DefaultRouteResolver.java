package ai.openclaw.opclaw.app.runtime;

import ai.openclaw.opclaw.core.model.ChatType;
import ai.openclaw.opclaw.core.model.InboundMessage;
import ai.openclaw.opclaw.core.model.ResolvedRoute;
import ai.openclaw.opclaw.core.model.SessionKey;
import ai.openclaw.opclaw.core.spi.RouteResolver;

public class DefaultRouteResolver implements RouteResolver {
    private final String defaultAgentId;

    public DefaultRouteResolver(String defaultAgentId) {
        this.defaultAgentId = defaultAgentId;
    }

    @Override
    public ResolvedRoute resolve(InboundMessage inboundMessage) {
        SessionKey mainSessionKey = SessionKey.main(defaultAgentId);
        SessionKey sessionKey = inboundMessage.chatType() == ChatType.GROUP
                ? SessionKey.group(defaultAgentId, inboundMessage.channel(), inboundMessage.targetId())
                : SessionKey.direct(defaultAgentId, inboundMessage.channel(), inboundMessage.senderId());
        String matchedBy = inboundMessage.chatType() == ChatType.GROUP ? "group" : "direct";
        return new ResolvedRoute(defaultAgentId, sessionKey, mainSessionKey, matchedBy);
    }
}