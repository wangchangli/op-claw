package ai.openclaw.opclaw.core.spi;

import ai.openclaw.opclaw.core.model.InboundMessage;
import ai.openclaw.opclaw.core.model.ResolvedRoute;

public interface RouteResolver {
    ResolvedRoute resolve(InboundMessage inboundMessage);
}