package um.edu.ar.catalogo_programacion2.infrastructure.persistence.catalog;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import um.edu.ar.catalogo_programacion2.application.integration.CatedraSnapshot;
import um.edu.ar.catalogo_programacion2.application.integration.CatalogSnapshotStore;
import um.edu.ar.catalogo_programacion2.domain.catalog.model.CatalogVersion;

@Component
public class JpaCatalogSnapshotStore implements CatalogSnapshotStore {

    private final SpringDataProfessionalCategoryRepository categoryRepository;
    private final SpringDataProfessionalRepository professionalRepository;
    private final SpringDataWeeklyScheduleRepository scheduleRepository;
    private final SpringDataCatalogSyncStateRepository syncStateRepository;

    public JpaCatalogSnapshotStore(
        SpringDataProfessionalCategoryRepository categoryRepository,
        SpringDataProfessionalRepository professionalRepository,
        SpringDataWeeklyScheduleRepository scheduleRepository,
        SpringDataCatalogSyncStateRepository syncStateRepository
    ) {
        this.categoryRepository = categoryRepository;
        this.professionalRepository = professionalRepository;
        this.scheduleRepository = scheduleRepository;
        this.syncStateRepository = syncStateRepository;
    }

    @Override
    @Transactional
    public void replaceSnapshot(CatedraSnapshot snapshot) {
        CatalogSyncStateJpaEntity syncState = syncStateRepository.findByIdForUpdate(1)
            .orElseThrow(() -> new IllegalStateException("Catalog sync state row is missing."));
        if (snapshot.snapshotVersion() < syncState.toDomain().version()) {
            throw new IllegalStateException("Fetched snapshot is older than the current local catalog version.");
        }

        // Primero se eliminan las tablas dependientes; cualquier error revierte toda esta transacción.
        scheduleRepository.deleteAllInBatch();
        professionalRepository.deleteAllInBatch();
        categoryRepository.deleteAllInBatch();

        categoryRepository.saveAllAndFlush(
            snapshot.professionalCategories().stream()
                .map(ProfessionalCategoryJpaEntity::new)
                .toList()
        );
        professionalRepository.saveAllAndFlush(
            snapshot.professionals().stream()
                .map(professional -> new ProfessionalJpaEntity(
                    professional,
                    categoryRepository.getReferenceById(professional.categoryId())
                ))
                .toList()
        );
        scheduleRepository.saveAllAndFlush(
            snapshot.weeklySchedules().stream()
                .map(schedule -> new WeeklyScheduleJpaEntity(
                    schedule,
                    professionalRepository.getReferenceById(schedule.professionalId())
                ))
                .toList()
        );

        // La versión se persiste al final y queda atómica con las tres colecciones.
        syncState.update(new CatalogVersion(snapshot.snapshotVersion(), snapshot.generatedAt()));
    }
}
