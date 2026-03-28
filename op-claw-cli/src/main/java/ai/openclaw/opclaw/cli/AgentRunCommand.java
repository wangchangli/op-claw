package ai.openclaw.opclaw.cli;

import picocli.CommandLine.Command;
import picocli.CommandLine.Option;

@Command(name = "agent-run", description = "Placeholder for a direct single-turn agent run.")
public class AgentRunCommand implements Runnable {
    @Option(names = {"-m", "--message"}, required = true, description = "User message to send.")
    private String message;

    @Override
    public void run() {
        System.out.println("Direct agent invocation is not wired yet.");
        System.out.println("Captured message: " + message);
    }
}