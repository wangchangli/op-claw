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
import okhttp3.mockwebserver.RecordedRequest;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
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

    @BeforeEach
    void resetStorage() throws IOException {
      Path sessionsDir = storageRoot.resolve("sessions");
      if (!Files.exists(sessionsDir)) {
        Files.createDirectories(sessionsDir);
        return;
      }
      try (var stream = Files.list(sessionsDir)) {
        for (Path file : stream.toList()) {
          Files.deleteIfExists(file);
        }
      }
    }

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

        RecordedRequest firstProviderRequest = MOCK_WEB_SERVER.takeRequest();
        RecordedRequest secondProviderRequest = MOCK_WEB_SERVER.takeRequest();
        assertProviderRequest(firstProviderRequest, "test-key", List.of(message("user", "你好")));
        assertProviderRequest(
          secondProviderRequest,
          "test-key",
          List.of(
            message("user", "你好"),
            message("assistant", "第一条回复"),
            message("user", "继续")));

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

        MOCK_WEB_SERVER.takeRequest();
        MOCK_WEB_SERVER.takeRequest();
    }

    @Test
    void shouldUseGroupSessionScopeForRoomMessages() throws Exception {
        MOCK_WEB_SERVER.enqueue(jsonResponse("room-1-a"));
        MOCK_WEB_SERVER.enqueue(jsonResponse("room-1-b"));
        MOCK_WEB_SERVER.enqueue(jsonResponse("room-2"));

        ResponseEntity<String> firstResponse = sendMessage("user-a", "群里第一条", "group", "room-1");
        ResponseEntity<String> secondResponse = sendMessage("user-b", "群里第二条", "group", "room-1");
        ResponseEntity<String> thirdResponse = sendMessage("user-a", "另一个群", "group", "room-2");

        JsonNode firstJson = OBJECT_MAPPER.readTree(firstResponse.getBody());
        JsonNode secondJson = OBJECT_MAPPER.readTree(secondResponse.getBody());
        JsonNode thirdJson = OBJECT_MAPPER.readTree(thirdResponse.getBody());

        assertThat(firstJson.get("sessionKey").asText()).isEqualTo("agent:main:http-test:group:room-1");
        assertThat(secondJson.get("sessionKey").asText()).isEqualTo(firstJson.get("sessionKey").asText());
        assertThat(thirdJson.get("sessionKey").asText()).isEqualTo("agent:main:http-test:group:room-2");
        assertThat(thirdJson.get("sessionKey").asText()).isNotEqualTo(firstJson.get("sessionKey").asText());

        MOCK_WEB_SERVER.takeRequest();
        MOCK_WEB_SERVER.takeRequest();
        MOCK_WEB_SERVER.takeRequest();
    }

    private ResponseEntity<String> sendMessage(String senderId, String text) {
        return sendMessage(senderId, text, "direct", null);
    }

    private ResponseEntity<String> sendMessage(String senderId, String text, String chatType, String targetId) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        String body = """
                {
                  "channel": "http-test",
                  "senderId": "%s",
                  "chatType": "%s",
                  "targetId": %s,
                  "text": "%s"
                }
                """.formatted(senderId, chatType, jsonStringOrNull(targetId), text);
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

              private void assertProviderRequest(RecordedRequest request, String apiKey, List<JsonNode> expectedMessages)
                  throws Exception {
                assertThat(request.getHeader(HttpHeaders.AUTHORIZATION)).isEqualTo("Bearer " + apiKey);
                JsonNode requestJson = OBJECT_MAPPER.readTree(request.getBody().readUtf8());
                assertThat(requestJson.get("model").asText()).isEqualTo("test-model");
                assertThat(requestJson.get("messages")).hasSize(expectedMessages.size());
                for (int index = 0; index < expectedMessages.size(); index++) {
                  assertThat(requestJson.get("messages").get(index)).isEqualTo(expectedMessages.get(index));
                }
              }

              private JsonNode message(String role, String content) throws Exception {
                return OBJECT_MAPPER.readTree("""
                    {
                      "role": "%s",
                      "content": "%s"
                    }
                    """.formatted(role, content));
              }

              private String jsonStringOrNull(String value) {
                return value == null ? "null" : '"' + value + '"';
              }
}