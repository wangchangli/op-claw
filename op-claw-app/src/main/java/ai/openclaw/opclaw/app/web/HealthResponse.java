package ai.openclaw.opclaw.app.web;

import java.util.Map;

public record HealthResponse(String status, Map<String, Object> details) {
}