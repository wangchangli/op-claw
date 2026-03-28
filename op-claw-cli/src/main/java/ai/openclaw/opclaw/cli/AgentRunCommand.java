package ai.openclaw.opclaw.cli;

import ai.openclaw.opclaw.OpClawApplication;
import ai.openclaw.opclaw.core.model.ChatType;
import ai.openclaw.opclaw.core.model.InboundMessage;
import ai.openclaw.opclaw.core.model.ReplyPayload;
import ai.openclaw.opclaw.core.spi.AgentRuntime;
import java.time.Instant;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;
import picocli.CommandLine.Command;
import picocli.CommandLine.Option;

@Command(name = "agent-run", description = "Run a direct single-turn agent invocation through the Spring runtime.")
public class AgentRunCommand implements Runnable {
    @Option(names = {"-m", "--message"}, required = true, description = "User message to send.")
    private String message;

    @Option(names = {"-c", "--channel"}, defaultValue = "cli", description = "Channel id for the invocation.")
    private String channel;

    @Option(names = {"-s", "--sender"}, defaultValue = "cli-user", description = "Sender id for the invocation.")
    private String senderId;

    @Option(names = {"-t", "--chat-type"}, defaultValue = "direct", description = "Chat type: direct or group.")
    private String chatType;

    @Option(names = {"--target"}, description = "Target id. Defaults to sender for direct chats.")
    private String targetId;

    @Override
    public void run() {
        try (ConfigurableApplicationContext context = new SpringApplicationBuilder(OpClawApplication.class)
                .web(WebApplicationType.NONE)
                .logStartupInfo(false)
                .run()) {
            AgentRuntime agentRuntime = context.getBean(AgentRuntime.class);
            ChatType resolvedChatType = ChatType.fromString(chatType);
            String resolvedTargetId = resolvedChatType == ChatType.GROUP
                    ? defaultIfBlank(targetId, "cli-room")
                    : defaultIfBlank(targetId, senderId);

            InboundMessage inboundMessage = new InboundMessage(
                    defaultIfBlank(channel, "cli"),
                    null,
                    resolvedChatType,
                    defaultIfBlank(senderId, "cli-user"),
                    resolvedTargetId,
                    null,
                    message,
                    null,
                    Instant.now());
            ReplyPayload payload = agentRuntime.handle(inboundMessage);

            System.out.println("Session: " + payload.sessionKey().value());
            System.out.println("Reply: " + payload.text());
            System.out.println("Metadata: " + payload.metadata());
        }
    }

    private String defaultIfBlank(String value, String defaultValue) {
        return value == null || value.isBlank() ? defaultValue : value;
    }
}