package um.edu.ar.catalogo_programacion2.application.integration;

import java.time.Instant;

public record CatalogSyncMetadata(long currentVersion, long oldestAvailableVersion, Instant publishedAt) {
    public CatalogSyncMetadata {
        if (currentVersion < 0 || oldestAvailableVersion < 0) {
            throw new IllegalArgumentException("Catalog versions must not be negative.");
        }
        if (oldestAvailableVersion > currentVersion) {
            throw new IllegalArgumentException("Oldest available version cannot exceed current version.");
        }
        if (publishedAt == null) {
            throw new IllegalArgumentException("publishedAt is required.");
        }
    }
}
