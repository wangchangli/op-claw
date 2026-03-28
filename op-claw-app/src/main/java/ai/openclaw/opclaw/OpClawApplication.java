package ai.openclaw.opclaw;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class OpClawApplication {
    public static void main(String[] args) {
        SpringApplication.run(OpClawApplication.class, args);
    }
}