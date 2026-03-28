package ai.openclaw.opclaw.adapter.openai;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.util.List;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record OpenAiChatRequest(String model, List<Message> messages) {
    public record Message(String role, String content) {
    }
}