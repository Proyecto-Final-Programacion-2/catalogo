package um.edu.ar.catalogo_programacion2.application.integration;

import java.time.Instant;

public record CatalogUpdatedEvent(
    String eventId,
    String eventType,
    long newVersion,
    Instant occurredAt,
    String source,
    int schemaVersion
) {
    public CatalogUpdatedEvent {
        if (eventId == null || eventId.isBlank()) {
            throw new IllegalArgumentException("eventId is required.");
        }
        if (!"CatalogUpdated".equals(eventType)) {
            throw new IllegalArgumentException("eventType must be CatalogUpdated.");
        }
        if (newVersion < 1) {
            throw new IllegalArgumentException("newVersion must be positive.");
        }
        if (occurredAt == null) {
            throw new IllegalArgumentException("occurredAt is required.");
        }
        if (source == null || source.isBlank()) {
            throw new IllegalArgumentException("source is required.");
        }
        if (schemaVersion != 1) {
            throw new IllegalArgumentException("Unsupported CatalogUpdated schemaVersion.");
        }
    }
}
