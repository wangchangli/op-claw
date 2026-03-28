package ai.openclaw.opclaw.cli;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import picocli.CommandLine;

class ConfigValidateCommandTest {
    @TempDir
    Path tempDir;

    @Test
    void acceptsSpringStylePlaceholdersWithDefaults() throws Exception {
        Path configFile = tempDir.resolve("application.yml");
        Files.writeString(
                configFile,
                """
                opclaw:
                  gateway:
                    port: ${OP_CLAW_SERVER_PORT:18789}
                  agents:
                    default-agent-id: ${OP_CLAW_DEFAULT_AGENT_ID:main}
                  models:
                    providers:
                      openai:
                        base-url: ${OPENAI_BASE_URL:https://api.openai.com}
                        api-key: ${OPENAI_API_KEY:}
                        model: ${OPENAI_MODEL:gpt-4.1-mini}
                        timeout: PT30S
                  channels:
                    http:
                      enabled: true
                      token: ${OP_CLAW_HTTP_TOKEN:}
                      request-timeout: PT30S
                  storage:
                    root-dir: ${user.home}/.op-claw
                """);

        ByteArrayOutputStream stdout = new ByteArrayOutputStream();
        ByteArrayOutputStream stderr = new ByteArrayOutputStream();
        CommandLine commandLine = new CommandLine(new ConfigValidateCommand())
          .setOut(new PrintWriter(new PrintStream(stdout, true, StandardCharsets.UTF_8), true))
          .setErr(new PrintWriter(new PrintStream(stderr, true, StandardCharsets.UTF_8), true));

        int exitCode = commandLine.execute("-f", configFile.toString());

        assertEquals(0, exitCode);
        assertEquals("", stderr.toString(StandardCharsets.UTF_8));
    }
}