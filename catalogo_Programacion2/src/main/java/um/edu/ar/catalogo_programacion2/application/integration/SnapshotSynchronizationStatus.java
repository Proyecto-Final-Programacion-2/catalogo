package um.edu.ar.catalogo_programacion2.application.integration;

import java.time.Instant;

public record SnapshotSynchronizationStatus(
    String state,
    long currentCatalogVersion,
    Instant startedAt,
    Instant completedAt,
    Long snapshotVersion,
    String error
) {
}
