package ai.openclaw.opclaw.adapter.openai;

import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.web.reactive.function.client.WebClient;

public class OpenAiClient {
    private final WebClient webClient;

    public OpenAiClient(WebClient webClient) {
        this.webClient = webClient;
    }

    public OpenAiChatResponse createChatCompletion(OpenAiChatRequest request) {
        return webClient.post()
                .uri("/v1/chat/completions")
                .header(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
                .accept(MediaType.APPLICATION_JSON)
                .bodyValue(request)
                .retrieve()
                .bodyToMono(OpenAiChatResponse.class)
                .block();
    }
}