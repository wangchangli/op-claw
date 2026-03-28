package ai.openclaw.opclaw.app.config;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.nio.file.Path;
import java.time.Duration;
import org.springframework.validation.annotation.Validated;
import org.springframework.boot.context.properties.ConfigurationProperties;

@Validated
@ConfigurationProperties(prefix = "opclaw")
public class OpClawProperties {
    @Valid
    private Gateway gateway = new Gateway();

    @Valid
    private Agents agents = new Agents();

    @Valid
    private Channels channels = new Channels();

    @Valid
    private Storage storage = new Storage();

    public Gateway getGateway() {
        return gateway;
    }

    public void setGateway(Gateway gateway) {
        this.gateway = gateway;
    }

    public Agents getAgents() {
        return agents;
    }

    public void setAgents(Agents agents) {
        this.agents = agents;
    }

    public Channels getChannels() {
        return channels;
    }

    public void setChannels(Channels channels) {
        this.channels = channels;
    }

    public Storage getStorage() {
        return storage;
    }

    public void setStorage(Storage storage) {
        this.storage = storage;
    }

    public void validate() {
        if (gateway == null || gateway.getPort() < 1) {
            throw new IllegalStateException("opclaw.gateway.port must be greater than 0");
        }
        if (agents == null || agents.getDefaultAgentId() == null || agents.getDefaultAgentId().isBlank()) {
            throw new IllegalStateException("opclaw.agents.default-agent-id must not be blank");
        }
        if (channels == null || channels.getHttp() == null || channels.getHttp().getRequestTimeout() == null) {
            throw new IllegalStateException("opclaw.channels.http.request-timeout must not be null");
        }
        if (storage == null || storage.getRootDir() == null) {
            throw new IllegalStateException("opclaw.storage.root-dir must not be null");
        }
    }

    public static class Gateway {
        @Min(1)
        private int port = 18789;

        public int getPort() {
            return port;
        }

        public void setPort(int port) {
            this.port = port;
        }
    }

    public static class Agents {
        @NotBlank
        private String defaultAgentId = "main";

        public String getDefaultAgentId() {
            return defaultAgentId;
        }

        public void setDefaultAgentId(String defaultAgentId) {
            this.defaultAgentId = defaultAgentId;
        }
    }

    public static class Channels {
        @Valid
        private Http http = new Http();

        public Http getHttp() {
            return http;
        }

        public void setHttp(Http http) {
            this.http = http;
        }

        public static class Http {
            private boolean enabled = true;
            private String token = "";
            @NotNull
            private Duration requestTimeout = Duration.ofSeconds(30);

            public boolean isEnabled() {
                return enabled;
            }

            public void setEnabled(boolean enabled) {
                this.enabled = enabled;
            }

            public String getToken() {
                return token;
            }

            public void setToken(String token) {
                this.token = token;
            }

            public Duration getRequestTimeout() {
                return requestTimeout;
            }

            public void setRequestTimeout(Duration requestTimeout) {
                this.requestTimeout = requestTimeout;
            }
        }
    }

    public static class Storage {
        @NotNull
        private Path rootDir = Path.of(System.getProperty("user.home"), ".op-claw");

        public Path getRootDir() {
            return rootDir;
        }

        public void setRootDir(Path rootDir) {
            this.rootDir = rootDir;
        }
    }
}