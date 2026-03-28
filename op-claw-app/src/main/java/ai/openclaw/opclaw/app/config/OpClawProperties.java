package ai.openclaw.opclaw.app.config;

import java.nio.file.Path;
import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "opclaw")
public class OpClawProperties {
    private Gateway gateway = new Gateway();
    private Agents agents = new Agents();
    private Channels channels = new Channels();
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

    public static class Gateway {
        private int port = 18789;

        public int getPort() {
            return port;
        }

        public void setPort(int port) {
            this.port = port;
        }
    }

    public static class Agents {
        private String defaultAgentId = "main";

        public String getDefaultAgentId() {
            return defaultAgentId;
        }

        public void setDefaultAgentId(String defaultAgentId) {
            this.defaultAgentId = defaultAgentId;
        }
    }

    public static class Channels {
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
        private Path rootDir = Path.of(System.getProperty("user.home"), ".op-claw");

        public Path getRootDir() {
            return rootDir;
        }

        public void setRootDir(Path rootDir) {
            this.rootDir = rootDir;
        }
    }
}