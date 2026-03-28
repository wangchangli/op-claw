package ai.openclaw.opclaw.core.model;

import java.util.Objects;

public record RoutePeer(ChatType kind, String id) {
    public RoutePeer {
        Objects.requireNonNull(kind, "kind must not be null");
        Objects.requireNonNull(id, "id must not be null");
    }
}