package ai.openclaw.opclaw.core.spi;

import ai.openclaw.opclaw.core.model.InboundMessage;
import ai.openclaw.opclaw.core.model.ReplyPayload;

public interface AgentRuntime {
    ReplyPayload handle(InboundMessage inboundMessage);
}