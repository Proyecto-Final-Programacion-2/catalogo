package um.edu.ar.catalogo_programacion2.infrastructure.persistence.catalog;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;
import um.edu.ar.catalogo_programacion2.application.integration.CatedraSnapshot;
import um.edu.ar.catalogo_programacion2.domain.catalog.model.CatalogVersion;
import um.edu.ar.catalogo_programacion2.domain.catalog.model.Professional;
import um.edu.ar.catalogo_programacion2.domain.catalog.model.ProfessionalCategory;
import um.edu.ar.catalogo_programacion2.domain.catalog.model.WeeklySchedule;

import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@Transactional
class CatalogSnapshotReplacementTests {

    private static final Instant CREATED_AT = Instant.parse("2026-07-01T12:00:00Z");
    private static final Instant UPDATED_AT = Instant.parse("2026-09-10T13:40:00Z");

    @Autowired
    private JpaCatalogSnapshotStore snapshotStore;

    @Autowired
    private SpringDataProfessionalCategoryRepository categoryRepository;

    @Autowired
    private SpringDataProfessionalRepository professionalRepository;

    @Autowired
    private SpringDataWeeklyScheduleRepository scheduleRepository;

    @Autowired
    private SpringDataCatalogSyncStateRepository syncStateRepository;

    @BeforeEach
    void clearLocalCatalog() {
        snapshotStore.replaceSnapshot(emptySnapshot(0));
    }

    @Test
    void replacesAllCollectionsAndAdvancesVersionAfterPersistence() {
        CatedraSnapshot snapshot = snapshotWithRecords(7);

        snapshotStore.replaceSnapshot(snapshot);

        assertThat(categoryRepository.findById(1L).orElseThrow().toDomain())
            .isEqualTo(snapshot.professionalCategories().getFirst());
        assertThat(professionalRepository.findById(15L).orElseThrow().toDomain())
            .isEqualTo(snapshot.professionals().getFirst());
        assertThat(scheduleRepository.findById(21L).orElseThrow().toDomain())
            .isEqualTo(snapshot.weeklySchedules().getFirst());
        assertVersion(7, snapshot.generatedAt());
    }

    @Test
    void failedReplacementRollsBackDeletedCollectionsAndVersion() {
        CatedraSnapshot previous = snapshotWithRecords(6);
        snapshotStore.replaceSnapshot(previous);
        CatedraSnapshot invalid = new CatedraSnapshot(
            7,
            Instant.parse("2026-09-11T13:44:59Z"),
            List.of(),
            List.of(new Professional(16L, 999L, "Luis", "Pérez", true, CREATED_AT, UPDATED_AT)),
            List.of()
        );

        assertThatThrownBy(() -> snapshotStore.replaceSnapshot(invalid))
            .isInstanceOf(RuntimeException.class);

        assertThat(categoryRepository.findById(1L)).isPresent();
        assertThat(professionalRepository.findById(15L)).isPresent();
        assertThat(scheduleRepository.findById(21L)).isPresent();
        assertVersion(6, previous.generatedAt());
    }

    @Test
    void rejectsOlderSnapshotWithoutReplacingCurrentCatalog() {
        CatedraSnapshot current = snapshotWithRecords(7);
        snapshotStore.replaceSnapshot(current);

        assertThatThrownBy(() -> snapshotStore.replaceSnapshot(snapshotWithRecords(6)))
            .isInstanceOf(IllegalStateException.class)
            .hasMessageContaining("older");

        assertThat(categoryRepository.findById(1L).orElseThrow().toDomain())
            .isEqualTo(current.professionalCategories().getFirst());
        assertVersion(7, current.generatedAt());
    }

    private void assertVersion(long expectedVersion, Instant expectedUpdatedAt) {
        CatalogVersion version = syncStateRepository.findById(1).orElseThrow().toDomain();
        assertThat(version.version()).isEqualTo(expectedVersion);
        assertThat(version.updatedAt()).isEqualTo(expectedUpdatedAt);
    }

    private CatedraSnapshot snapshotWithRecords(long version) {
        return new CatedraSnapshot(
            version,
            Instant.parse("2026-09-10T13:44:59Z"),
            List.of(new ProfessionalCategory(
                1L, "Clínica médica", "Atención clínica general", true, CREATED_AT, UPDATED_AT
            )),
            List.of(new Professional(
                15L, 1L, "Ana", "Gómez", true, CREATED_AT, UPDATED_AT
            )),
            List.of(new WeeklySchedule(
                21L,
                15L,
                DayOfWeek.MONDAY,
                LocalTime.of(9, 0),
                LocalTime.NOON,
                30,
                true,
                CREATED_AT,
                UPDATED_AT
            ))
        );
    }

    private CatedraSnapshot emptySnapshot(long version) {
        return new CatedraSnapshot(
            version,
            Instant.parse("2026-09-10T13:44:59Z"),
            List.of(),
            List.of(),
            List.of()
        );
    }
}
