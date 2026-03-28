package ai.openclaw.opclaw.adapter.http;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableConfigurationProperties(HttpChannelProperties.class)
public class HttpAdapterConfiguration {
}