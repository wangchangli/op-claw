package ai.openclaw.opclaw.app.config;

import ai.openclaw.opclaw.app.runtime.DefaultAgentRuntime;
import ai.openclaw.opclaw.app.runtime.DefaultRouteResolver;
import ai.openclaw.opclaw.app.storage.FileSessionStore;
import ai.openclaw.opclaw.core.spi.AgentRuntime;
import ai.openclaw.opclaw.core.spi.ModelProvider;
import ai.openclaw.opclaw.core.spi.RouteResolver;
import ai.openclaw.opclaw.core.spi.SessionStore;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class CoreRuntimeConfiguration {
    @Bean
    RouteResolver routeResolver(OpClawProperties properties) {
        properties.validate();
        return new DefaultRouteResolver(properties.getAgents().getDefaultAgentId());
    }

    @Bean
    SessionStore sessionStore(OpClawProperties properties) {
        return new FileSessionStore(properties.getStorage().getRootDir());
    }

    @Bean
    AgentRuntime agentRuntime(RouteResolver routeResolver, SessionStore sessionStore, ModelProvider modelProvider) {
        return new DefaultAgentRuntime(routeResolver, sessionStore, modelProvider);
    }
}