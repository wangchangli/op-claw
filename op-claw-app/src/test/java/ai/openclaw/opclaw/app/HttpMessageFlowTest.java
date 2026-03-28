package ai.openclaw.opclaw.app;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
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
class HttpMessageFlowTest {
    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();
    private static final MockWebServer MOCK_WEB_SERVER = new MockWebServer();
    private static Path storageRoot;

    @LocalServerPort
    private int port;

    @Autowired
    private TestRestTemplate restTemplate;

    @BeforeAll
    static void setUp() throws IOException {
        storageRoot = Files.createTempDirectory("op-claw-test-storage");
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
    }

    @Test
    void shouldReplyAndReuseSameTranscriptForSameSender() throws Exception {
        MOCK_WEB_SERVER.enqueue(jsonResponse("第一条回复"));
        MOCK_WEB_SERVER.enqueue(jsonResponse("第二条回复"));

        ResponseEntity<String> firstResponse = sendMessage("user-001", "你好");
        ResponseEntity<String> secondResponse = sendMessage("user-001", "继续");

        assertThat(firstResponse.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(secondResponse.getStatusCode()).isEqualTo(HttpStatus.OK);

        JsonNode firstJson = OBJECT_MAPPER.readTree(firstResponse.getBody());
        JsonNode secondJson = OBJECT_MAPPER.readTree(secondResponse.getBody());

        assertThat(firstJson.get("reply").asText()).isEqualTo("第一条回复");
        assertThat(secondJson.get("reply").asText()).isEqualTo("第二条回复");
        assertThat(firstJson.get("sessionKey").asText())
                .isEqualTo("agent:main:http-test:direct:user-001");
        assertThat(secondJson.get("sessionKey").asText())
                .isEqualTo(firstJson.get("sessionKey").asText());

        List<Path> transcriptFiles;
        try (var stream = Files.list(storageRoot.resolve("sessions"))) {
            transcriptFiles = stream.toList();
        }
        assertThat(transcriptFiles).hasSize(1);

        List<String> transcriptLines = Files.readAllLines(transcriptFiles.getFirst(), StandardCharsets.UTF_8);
        assertThat(transcriptLines).hasSize(4);
    }

    @Test
    void shouldCreateDifferentSessionForDifferentSender() throws Exception {
        MOCK_WEB_SERVER.enqueue(jsonResponse("A"));
        MOCK_WEB_SERVER.enqueue(jsonResponse("B"));

        ResponseEntity<String> firstResponse = sendMessage("user-a", "hello");
        ResponseEntity<String> secondResponse = sendMessage("user-b", "hello");

        JsonNode firstJson = OBJECT_MAPPER.readTree(firstResponse.getBody());
        JsonNode secondJson = OBJECT_MAPPER.readTree(secondResponse.getBody());

        assertThat(firstJson.get("sessionKey").asText()).isNotEqualTo(secondJson.get("sessionKey").asText());
    }

    private ResponseEntity<String> sendMessage(String senderId, String text) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        String body = """
                {
                  "channel": "http-test",
                  "senderId": "%s",
                  "chatType": "direct",
                  "text": "%s"
                }
                """.formatted(senderId, text);
        return restTemplate.exchange(
                "http://localhost:" + port + "/api/messages",
                HttpMethod.POST,
                new HttpEntity<>(body, headers),
                String.class);
    }

    private MockResponse jsonResponse(String content) {
        return new MockResponse()
                .setHeader(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
                .setBody("""
                        {
                          "choices": [
                            {
                              "message": {
                                "role": "assistant",
                                "content": "%s"
                              }
                            }
                          ]
                        }
                        """.formatted(content));
    }
}