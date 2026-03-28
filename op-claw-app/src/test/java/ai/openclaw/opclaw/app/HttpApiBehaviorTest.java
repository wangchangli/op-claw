package ai.openclaw.opclaw.app;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class HttpApiBehaviorTest {
    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();
    private static final MockWebServer MOCK_WEB_SERVER = new MockWebServer();
    private static Path storageRoot;

    @LocalServerPort
    private int port;

    @Autowired
    private TestRestTemplate restTemplate;

    @BeforeAll
    static void setUp() throws IOException {
        storageRoot = Files.createTempDirectory("op-claw-api-behavior");
        MOCK_WEB_SERVER.start();
    }

    @AfterAll
    static void tearDown() throws IOException {
        MOCK_WEB_SERVER.shutdown();
    }

    @DynamicPropertySource
    static void registerProperties(DynamicPropertyRegistry registry) {
        registry.add("opclaw.models.providers.openai.base-url", () -> MOCK_WEB_SERVER.url("/").toString());
        registry.add("opclaw.models.providers.openai.api-key", () -> "test-key");
        registry.add("opclaw.models.providers.openai.model", () -> "test-model");
        registry.add("opclaw.storage.root-dir", () -> storageRoot.toString());
        registry.add("opclaw.channels.http.token", () -> "secret-token");
    }

    @Test
    void shouldExposeHealthEndpoint() throws Exception {
        ResponseEntity<String> response = restTemplate.getForEntity("http://localhost:" + port + "/api/health", String.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        JsonNode json = OBJECT_MAPPER.readTree(response.getBody());
        assertThat(json.get("status").asText()).isEqualTo("ok");
        assertThat(json.get("details").get("defaultAgentId").asText()).isEqualTo("main");
        assertThat(json.get("details").get("openAiModel").asText()).isEqualTo("test-model");
    }

    @Test
    void shouldReturnStructuredValidationError() throws Exception {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.set("X-Op-Claw-Token", "secret-token");

        ResponseEntity<String> response = restTemplate.exchange(
                "http://localhost:" + port + "/api/messages",
                HttpMethod.POST,
                new HttpEntity("""
                        {
                          "channel": "http-test",
                          "chatType": "direct",
                          "text": ""
                        }
                        """, headers),
                String.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        JsonNode json = OBJECT_MAPPER.readTree(response.getBody());
        assertThat(json.get("code").asText()).isEqualTo("validation_error");
        assertThat(json.get("details")).isNotEmpty();
    }

    @Test
    void shouldReturnStructuredUnauthorizedError() throws Exception {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.set("X-Op-Claw-Token", "wrong-token");

        ResponseEntity<String> response = restTemplate.exchange(
                "http://localhost:" + port + "/api/messages",
                HttpMethod.POST,
                new HttpEntity("""
                        {
                          "channel": "http-test",
                          "senderId": "user-001",
                          "chatType": "direct",
                          "text": "hello"
                        }
                        """, headers),
                String.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        JsonNode json = OBJECT_MAPPER.readTree(response.getBody());
        assertThat(json.get("code").asText()).isEqualTo("unauthorized");
    }

    @Test
    void shouldReturnStructuredProviderError() throws Exception {
        MOCK_WEB_SERVER.enqueue(new MockResponse()
                .setHeader(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
                .setBody("""
                        {
                          "choices": []
                        }
                        """));

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.set("X-Op-Claw-Token", "secret-token");

        ResponseEntity<String> response = restTemplate.exchange(
                "http://localhost:" + port + "/api/messages",
                HttpMethod.POST,
                new HttpEntity("""
                        {
                          "channel": "http-test",
                          "senderId": "user-001",
                          "chatType": "direct",
                          "text": "hello"
                        }
                        """, headers),
                String.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_GATEWAY);
        JsonNode json = OBJECT_MAPPER.readTree(response.getBody());
        assertThat(json.get("code").asText()).isEqualTo("provider_error");
    }
}