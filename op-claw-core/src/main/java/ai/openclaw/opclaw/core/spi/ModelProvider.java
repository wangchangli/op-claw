package ai.openclaw.opclaw.core.spi;

import ai.openclaw.opclaw.core.model.AgentRequest;
import ai.openclaw.opclaw.core.model.AgentResponse;

public interface ModelProvider {
    String id();

    AgentResponse generate(AgentRequest request);
}