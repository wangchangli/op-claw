package ai.openclaw.opclaw.cli;

import picocli.CommandLine;
import picocli.CommandLine.Command;

@Command(
        name = "op-claw",
        mixinStandardHelpOptions = true,
        description = "Minimal CLI for the op-claw Java MVP.",
        subcommands = {
            GatewayRunCommand.class,
            ConfigValidateCommand.class,
            AgentRunCommand.class,
            StatusCommand.class
        })
public class OpClawCli implements Runnable {
    public static void main(String[] args) {
        int exitCode = new CommandLine(new OpClawCli()).execute(args);
        System.exit(exitCode);
    }

    @Override
    public void run() {
        new CommandLine(this).usage(System.out);
    }
}