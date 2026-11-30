package um.edu.ar.catalogo_programacion2.infrastructure.persistence.catalog;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;
import um.edu.ar.catalogo_programacion2.application.integration.CatalogChanges;
import um.edu.ar.catalogo_programacion2.application.integration.CatedraSnapshot;
import um.edu.ar.catalogo_programacion2.application.integration.CatalogUpdatedEvent;
import um.edu.ar.catalogo_programacion2.application.integration.ChangedCatalogEntities;
import um.edu.ar.catalogo_programacion2.application.integration.VersionedCatalogChanges;
import um.edu.ar.catalogo_programacion2.domain.catalog.model.CatalogVersion;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Transactional
class CatalogIncrementalStoreTests {

    private static final Instant PUBLISHED_AT = Instant.parse("2026-09-10T13:44:59Z");

    @Autowired
    private JpaCatalogIncrementalStore incrementalStore;

    @Autowired
    private SpringDataCatalogSyncStateRepository syncStateRepository;

    @Autowired
    private SpringDataProcessedCatalogEventRepository processedEventRepository;

    @Test
    void commitsCatalogVersionAndEventIdempotencyRecordTogether() {
        CatalogUpdatedEvent event = new CatalogUpdatedEvent(
            "incremental-event-1",
            "CatalogUpdated",
            1,
            PUBLISHED_AT,
            "catedra",
            1
        );
        VersionedCatalogChanges change = new VersionedCatalogChanges(
            1,
            new CatalogChanges(1, Set.of(), Set.of(), Set.of()),
            new ChangedCatalogEntities(Map.of(), Map.of(), Map.of())
        );

        incrementalStore.applyIncremental(event, 0, 1, PUBLISHED_AT, List.of(change));

        assertThat(syncStateRepository.findById(1).orElseThrow().toDomain())
            .isEqualTo(new CatalogVersion(1, PUBLISHED_AT));
        assertThat(processedEventRepository.existsById(event.eventId())).isTrue();
    }

    @Test
    void treatsAlreadyAppliedEventAsIdempotent() {
        CatalogUpdatedEvent event = new CatalogUpdatedEvent(
            "incremental-event-1",
            "CatalogUpdated",
            1,
            PUBLISHED_AT,
            "catedra",
            1
        );
        VersionedCatalogChanges change = new VersionedCatalogChanges(
            1,
            new CatalogChanges(1, Set.of(), Set.of(), Set.of()),
            new ChangedCatalogEntities(Map.of(), Map.of(), Map.of())
        );

        incrementalStore.applyIncremental(event, 0, 1, PUBLISHED_AT, List.of(change));
        incrementalStore.applyIncremental(event, 0, 1, PUBLISHED_AT, List.of(change));

        assertThat(syncStateRepository.findById(1).orElseThrow().toDomain().version()).isEqualTo(1);
        assertThat(processedEventRepository.count()).isEqualTo(1);
    }

    @Test
    void atomicallyReplacesCatalogAndRecordsEventAfterHistoryGap() {
        CatalogUpdatedEvent event = new CatalogUpdatedEvent(
            "snapshot-recovery-event",
            "CatalogUpdated",
            3,
            PUBLISHED_AT,
            "catedra",
            1
        );
        CatedraSnapshot snapshot = new CatedraSnapshot(
            4,
            PUBLISHED_AT,
            List.of(),
            List.of(),
            List.of()
        );

        incrementalStore.replaceWithSnapshotAndRecordEvent(snapshot, event);

        assertThat(syncStateRepository.findById(1).orElseThrow().toDomain())
            .isEqualTo(new CatalogVersion(4, PUBLISHED_AT));
        assertThat(processedEventRepository.existsById(event.eventId())).isTrue();
    }
}
