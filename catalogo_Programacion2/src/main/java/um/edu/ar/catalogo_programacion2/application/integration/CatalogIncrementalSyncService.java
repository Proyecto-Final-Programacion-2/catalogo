package um.edu.ar.catalogo_programacion2.application.integration;

import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
@ConditionalOnExpression("'${app.catedra.redis.host:}' != ''")
public class CatalogIncrementalSyncService {

    private final CatedraSyncReadPort catedraSyncReadPort;
    private final CatalogIncrementalStore catalogIncrementalStore;

    public CatalogIncrementalSyncService(
        CatedraSyncReadPort catedraSyncReadPort,
        CatalogIncrementalStore catalogIncrementalStore
    ) {
        this.catedraSyncReadPort = catedraSyncReadPort;
        this.catalogIncrementalStore = catalogIncrementalStore;
    }

    public void process(CatalogUpdatedEvent event) {
        if (catalogIncrementalStore.isEventProcessed(event.eventId())) {
            return;
        }

        long localVersion = catalogIncrementalStore.currentVersion();
        if (event.newVersion() <= localVersion) {
            // Stale notifications are recorded so Kafka redelivery is idempotent.
            catalogIncrementalStore.recordProcessedEvent(event);
            return;
        }

        CatalogSyncMetadata metadata = catedraSyncReadPort.readMetadata();
        if (event.newVersion() > metadata.currentVersion()) {
            throw new CatalogHistoryUnavailableException(
                "CatalogUpdated refers to a version that is not available in Redis yet."
            );
        }
        if (localVersion < metadata.oldestAvailableVersion()) {
            throw new CatalogHistoryUnavailableException(
                "The local catalog is older than the retained Redis history; a full snapshot is required."
            );
        }

        long targetVersion = metadata.currentVersion();
        List<VersionedCatalogChanges> pendingChanges = new ArrayList<>();
        for (long version = localVersion + 1; version <= targetVersion; version++) {
            CatalogChanges changes = catedraSyncReadPort.readChanges(version);
            if (changes.version() != version) {
                throw new CatalogHistoryUnavailableException(
                    "Redis returned a change record for an unexpected catalog version."
                );
            }
            ChangedCatalogEntities entities = catedraSyncReadPort.readChangedEntities(changes);
            pendingChanges.add(new VersionedCatalogChanges(version, changes, entities));
        }

        catalogIncrementalStore.applyIncremental(
            event,
            localVersion,
            targetVersion,
            metadata.publishedAt(),
            List.copyOf(pendingChanges)
        );
    }
}
