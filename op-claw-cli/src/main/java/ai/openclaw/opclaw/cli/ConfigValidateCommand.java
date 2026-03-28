package ai.openclaw.opclaw.cli;

import java.nio.file.Files;
import java.nio.file.Path;
import picocli.CommandLine.Command;
import picocli.CommandLine.Option;

@Command(name = "config-validate", description = "Perform a basic existence check for a local config file.")
public class ConfigValidateCommand implements Runnable {
    @Option(names = {"-f", "--file"}, description = "Path to the config file.", defaultValue = "application.yml")
    private Path file;

    @Override
    public void run() {
        if (Files.exists(file) && Files.isReadable(file)) {
            System.out.println("Config file is readable: " + file.toAbsolutePath());
            return;
        }
        System.err.println("Config file is missing or unreadable: " + file.toAbsolutePath());
        System.exit(1);
    }
}