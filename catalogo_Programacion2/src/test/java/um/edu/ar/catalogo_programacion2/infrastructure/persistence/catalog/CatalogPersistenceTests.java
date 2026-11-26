package um.edu.ar.catalogo_programacion2.infrastructure.persistence.catalog;

import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;
import um.edu.ar.catalogo_programacion2.domain.catalog.model.CatalogVersion;
import um.edu.ar.catalogo_programacion2.domain.catalog.model.Professional;
import um.edu.ar.catalogo_programacion2.domain.catalog.model.ProfessionalCategory;
import um.edu.ar.catalogo_programacion2.domain.catalog.model.WeeklySchedule;

import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalTime;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Transactional
class CatalogPersistenceTests {

    @Autowired
    private SpringDataProfessionalCategoryRepository categoryRepository;

    @Autowired
    private SpringDataProfessionalRepository professionalRepository;

    @Autowired
    private SpringDataWeeklyScheduleRepository scheduleRepository;

    @Autowired
    private SpringDataCatalogSyncStateRepository syncStateRepository;

    @Autowired
    private EntityManager entityManager;

    @Test
    void flywayMigrationCreatesCatalogTablesAndInitialVersion() {
        // Flyway debe crear el esquema incluso desde una base vacía y dejar versión inicial conocida.
        CatalogVersion version = syncStateRepository.findById(1)
            .orElseThrow()
            .toDomain();

        assertThat(version.version()).isZero();
        assertThat(version.updatedAt()).isNotNull();
    }

    @Test
    void persistsCatalogRecordsAndTheirRelationships() {
        Instant createdAt = Instant.parse("2026-07-01T12:00:00Z");
        Instant updatedAt = Instant.parse("2026-09-10T13:40:00Z");
        ProfessionalCategory category = new ProfessionalCategory(
            1L, "Clínica médica", "Atención clínica general", true, createdAt, updatedAt
        );
        Professional professional = new Professional(
            15L, category.id(), "Ana", "Gómez", true, createdAt, updatedAt
        );
        WeeklySchedule schedule = new WeeklySchedule(
            21L,
            professional.id(),
            DayOfWeek.MONDAY,
            LocalTime.of(9, 0),
            LocalTime.NOON,
            30,
            true,
            createdAt,
            updatedAt
        );

        categoryRepository.saveAndFlush(new ProfessionalCategoryJpaEntity(category));
        professionalRepository.saveAndFlush(new ProfessionalJpaEntity(
            professional,
            categoryRepository.getReferenceById(category.id())
        ));
        scheduleRepository.saveAndFlush(new WeeklyScheduleJpaEntity(
            schedule,
            professionalRepository.getReferenceById(professional.id())
        ));
        // Fuerza lecturas reales de la base y evita que Hibernate responda desde su caché de sesión.
        entityManager.clear();

        assertThat(categoryRepository.findById(category.id()).orElseThrow().toDomain())
            .isEqualTo(category);
        assertThat(professionalRepository.findById(professional.id()).orElseThrow().toDomain())
            .isEqualTo(professional);
        assertThat(scheduleRepository.findById(schedule.id()).orElseThrow().toDomain())
            .isEqualTo(schedule);
    }
}
