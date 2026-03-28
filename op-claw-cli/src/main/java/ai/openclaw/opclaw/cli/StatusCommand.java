package ai.openclaw.opclaw.cli;

import java.nio.file.Path;
import picocli.CommandLine.Command;

@Command(name = "status", description = "Print the current MVP status summary.")
public class StatusCommand implements Runnable {
    @Override
    public void run() {
        System.out.println("op-claw MVP status");
        System.out.println("- Java target: 21");
        System.out.println("- Gateway port: 18789");
        System.out.println("- Session storage: " + Path.of(System.getProperty("user.home"), ".op-claw", "sessions"));
        System.out.println("- Active channel: http-test");
        System.out.println("- Active provider: openai-compatible");
    }
}