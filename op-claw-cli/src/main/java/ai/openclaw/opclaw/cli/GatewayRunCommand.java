package ai.openclaw.opclaw.cli;

import picocli.CommandLine.Command;

@Command(name = "gateway-run", description = "Print the Spring Boot run command for the MVP app.")
public class GatewayRunCommand implements Runnable {
    @Override
    public void run() {
        System.out.println("Run the gateway with: mvn -pl op-claw-app spring-boot:run");
    }
}