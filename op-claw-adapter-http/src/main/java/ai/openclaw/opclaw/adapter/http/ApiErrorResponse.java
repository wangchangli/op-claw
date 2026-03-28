package ai.openclaw.opclaw.adapter.http;

import java.time.Instant;
import java.util.List;

public record ApiErrorResponse(String code, String message, Instant timestamp, List<String> details) {
}