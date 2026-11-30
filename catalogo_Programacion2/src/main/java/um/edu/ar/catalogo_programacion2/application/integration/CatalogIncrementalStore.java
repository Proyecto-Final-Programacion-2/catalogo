package um.edu.ar.catalogo_programacion2.application.integration;

import java.time.Instant;
import java.util.List;

public interface CatalogIncrementalStore {

    long currentVersion();

    boolean isEventProcessed(String eventId);

    void recordProcessedEvent(CatalogUpdatedEvent event);

    void applyIncremental(
        CatalogUpdatedEvent event,
        long expectedLocalVersion,
        long finalVersion,
        Instant publishedAt,
        List<VersionedCatalogChanges> changes
    );

    void replaceWithSnapshotAndRecordEvent(CatedraSnapshot snapshot, CatalogUpdatedEvent event);
}
