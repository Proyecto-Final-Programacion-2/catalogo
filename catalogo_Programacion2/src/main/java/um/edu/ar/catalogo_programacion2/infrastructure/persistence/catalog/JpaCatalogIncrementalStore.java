package um.edu.ar.catalogo_programacion2.infrastructure.persistence.catalog;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import um.edu.ar.catalogo_programacion2.application.integration.CatedraSnapshot;
import um.edu.ar.catalogo_programacion2.application.integration.CatalogIncrementalStore;
import um.edu.ar.catalogo_programacion2.application.integration.CatalogSnapshotStore;
import um.edu.ar.catalogo_programacion2.application.integration.CatalogUpdatedEvent;
import um.edu.ar.catalogo_programacion2.application.integration.VersionedCatalogChanges;
import um.edu.ar.catalogo_programacion2.domain.catalog.model.CatalogVersion;

import java.time.Instant;
import java.util.List;

@Component
public class JpaCatalogIncrementalStore implements CatalogIncrementalStore {

    private final SpringDataProfessionalCategoryRepository categoryRepository;
    private final SpringDataProfessionalRepository professionalRepository;
    private final SpringDataWeeklyScheduleRepository scheduleRepository;
    private final SpringDataCatalogSyncStateRepository syncStateRepository;
    private final SpringDataProcessedCatalogEventRepository processedEventRepository;
    private final CatalogSnapshotStore catalogSnapshotStore;

    public JpaCatalogIncrementalStore(
        SpringDataProfessionalCategoryRepository categoryRepository,
        SpringDataProfessionalRepository professionalRepository,
        SpringDataWeeklyScheduleRepository scheduleRepository,
        SpringDataCatalogSyncStateRepository syncStateRepository,
        SpringDataProcessedCatalogEventRepository processedEventRepository,
        CatalogSnapshotStore catalogSnapshotStore
    ) {
        this.categoryRepository = categoryRepository;
        this.professionalRepository = professionalRepository;
        this.scheduleRepository = scheduleRepository;
        this.syncStateRepository = syncStateRepository;
        this.processedEventRepository = processedEventRepository;
        this.catalogSnapshotStore = catalogSnapshotStore;
    }

    @Override
    @Transactional(readOnly = true)
    public long currentVersion() {
        return syncStateRepository.findById(1)
            .orElseThrow(() -> new IllegalStateException("Catalog sync state row is missing."))
            .toDomain()
            .version();
    }

    @Override
    @Transactional(readOnly = true)
    public boolean isEventProcessed(String eventId) {
        return processedEventRepository.existsById(eventId);
    }

    @Override
    @Transactional
    public void recordProcessedEvent(CatalogUpdatedEvent event) {
        lockSyncState();
        if (!processedEventRepository.existsById(event.eventId())) {
            processedEventRepository.saveAndFlush(new ProcessedCatalogEventJpaEntity(event));
        }
    }

    @Override
    @Transactional
    public void applyIncremental(
        CatalogUpdatedEvent event,
        long expectedLocalVersion,
        long finalVersion,
        Instant publishedAt,
        List<VersionedCatalogChanges> changes
    ) {
        CatalogSyncStateJpaEntity syncState = lockSyncState();
        if (processedEventRepository.existsById(event.eventId())) {
            return;
        }

        long currentVersion = syncState.toDomain().version();
        if (currentVersion >= finalVersion) {
            processedEventRepository.saveAndFlush(new ProcessedCatalogEventJpaEntity(event));
            return;
        }
        if (currentVersion != expectedLocalVersion) {
            throw new IllegalStateException("Catalog version changed while incremental synchronization was prepared.");
        }
        if (finalVersion <= expectedLocalVersion
            || changes.size() != finalVersion - expectedLocalVersion) {
            throw new IllegalArgumentException("Incremental catalog versions are incomplete.");
        }

        long expectedVersion = expectedLocalVersion + 1;
        for (VersionedCatalogChanges versionedChanges : changes) {
            if (versionedChanges.version() != expectedVersion++) {
                throw new IllegalArgumentException("Incremental catalog versions are not contiguous.");
            }
            applyVersion(versionedChanges);
        }
        if (expectedVersion - 1 != finalVersion) {
            throw new IllegalArgumentException("Final catalog version does not match applied changes.");
        }

        syncState.update(new CatalogVersion(finalVersion, publishedAt));
        processedEventRepository.saveAndFlush(new ProcessedCatalogEventJpaEntity(event));
    }

    @Override
    @Transactional
    public void replaceWithSnapshotAndRecordEvent(CatedraSnapshot snapshot, CatalogUpdatedEvent event) {
        CatalogSyncStateJpaEntity syncState = lockSyncState();
        if (processedEventRepository.existsById(event.eventId())) {
            return;
        }
        long currentVersion = syncState.toDomain().version();
        if (snapshot.snapshotVersion() < event.newVersion() || snapshot.snapshotVersion() < currentVersion) {
            throw new IllegalStateException(
                "Fetched snapshot is older than the required event or current local catalog version."
            );
        }

        catalogSnapshotStore.replaceSnapshot(snapshot);
        processedEventRepository.saveAndFlush(new ProcessedCatalogEventJpaEntity(event));
    }

    private void applyVersion(VersionedCatalogChanges update) {
        var changes = update.changes();
        var entities = update.entities();

        // Delete dependents before parents; absent Hash fields represent removed source entities.
        scheduleRepository.deleteAllByIdInBatch(changes.weeklyScheduleIds().stream()
            .filter(id -> !entities.weeklySchedules().containsKey(id))
            .toList());
        professionalRepository.deleteAllByIdInBatch(changes.professionalIds().stream()
            .filter(id -> !entities.professionals().containsKey(id))
            .toList());
        categoryRepository.deleteAllByIdInBatch(changes.professionalCategoryIds().stream()
            .filter(id -> !entities.professionalCategories().containsKey(id))
            .toList());

        categoryRepository.saveAllAndFlush(entities.professionalCategories().values().stream()
            .map(ProfessionalCategoryJpaEntity::new)
            .toList());
        professionalRepository.saveAllAndFlush(entities.professionals().values().stream()
            .map(professional -> new ProfessionalJpaEntity(
                professional,
                categoryRepository.getReferenceById(professional.categoryId())
            ))
            .toList());
        scheduleRepository.saveAllAndFlush(entities.weeklySchedules().values().stream()
            .map(schedule -> new WeeklyScheduleJpaEntity(
                schedule,
                professionalRepository.getReferenceById(schedule.professionalId())
            ))
            .toList());
    }

    private CatalogSyncStateJpaEntity lockSyncState() {
        return syncStateRepository.findByIdForUpdate(1)
            .orElseThrow(() -> new IllegalStateException("Catalog sync state row is missing."));
    }
}
