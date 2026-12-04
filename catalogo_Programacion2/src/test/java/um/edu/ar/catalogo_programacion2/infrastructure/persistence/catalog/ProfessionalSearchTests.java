package um.edu.ar.catalogo_programacion2.infrastructure.persistence.catalog;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;
import um.edu.ar.catalogo_programacion2.application.catalog.SearchProfessionalsUseCase;
import um.edu.ar.catalogo_programacion2.domain.catalog.model.Professional;
import um.edu.ar.catalogo_programacion2.domain.catalog.model.ProfessionalCategory;
import um.edu.ar.catalogo_programacion2.domain.catalog.model.WeeklySchedule;

import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@Transactional
class ProfessionalSearchTests {

    private static final Instant CREATED_AT = Instant.parse("2026-07-01T12:00:00Z");

    @Autowired
    private SearchProfessionalsUseCase searchProfessionals;

    @Autowired
    private SpringDataProfessionalCategoryRepository categoryRepository;

    @Autowired
    private SpringDataProfessionalRepository professionalRepository;

    @Autowired
    private SpringDataWeeklyScheduleRepository scheduleRepository;

    @Test
    void filtersLocalCatalogByCategoryNameEnabledAndWeeklyAvailability() {
        ProfessionalCategory category = new ProfessionalCategory(
            901L, "Clinica", "Atencion general", true, CREATED_AT, CREATED_AT
        );
        categoryRepository.saveAndFlush(new ProfessionalCategoryJpaEntity(category));
        Professional ana = new Professional(
            901L, category.id(), "Ana", "Gomez", true, CREATED_AT, CREATED_AT
        );
        professionalRepository.saveAndFlush(new ProfessionalJpaEntity(
            ana,
            categoryRepository.getReferenceById(category.id())
        ));
        scheduleRepository.saveAndFlush(new WeeklyScheduleJpaEntity(
            new WeeklySchedule(
                901L,
                ana.id(),
                DayOfWeek.MONDAY,
                LocalTime.of(9, 0),
                LocalTime.NOON,
                30,
                true,
                CREATED_AT,
                CREATED_AT
            ),
            professionalRepository.getReferenceById(ana.id())
        ));

        var result = searchProfessionals.search(
            category.id(),
            "  ANA GOMEZ ",
            true,
            LocalDate.parse("2026-11-30"),
            0,
            10
        );

        assertThat(result.totalElements()).isEqualTo(1);
        assertThat(result.content()).singleElement().satisfies(item -> {
            assertThat(item.firstName()).isEqualTo("Ana");
            assertThat(item.categoryName()).isEqualTo("Clinica");
            assertThat(item.schedules()).hasSize(1);
            assertThat(item.schedules().getFirst().dayOfWeek()).isEqualTo(DayOfWeek.MONDAY);
        });
    }

    @Test
    void returnsEmptyPageWhenNoProfessionalMatchesAvailabilityDay() {
        var result = searchProfessionals.search(
            null,
            null,
            null,
            LocalDate.parse("2026-12-01"),
            0,
            20
        );

        assertThat(result.content()).isEmpty();
        assertThat(result.totalElements()).isZero();
        assertThat(result.totalPages()).isZero();
    }

    @Test
    void searchesWithoutNameFilter() {
        ProfessionalCategory category = new ProfessionalCategory(
            903L, "Odontologia", "Atencion dental", true, CREATED_AT, CREATED_AT
        );
        categoryRepository.saveAndFlush(new ProfessionalCategoryJpaEntity(category));
        Professional professional = new Professional(
            903L, category.id(), "Martin", "Lopez", true, CREATED_AT, CREATED_AT
        );
        professionalRepository.saveAndFlush(new ProfessionalJpaEntity(
            professional,
            categoryRepository.getReferenceById(category.id())
        ));

        var result = searchProfessionals.search(null, null, true, null, 0, 20);

        assertThat(result.content())
            .extracting(item -> item.id())
            .contains(professional.id());
    }

    @Test
    void rejectsInvalidPaginationAndCategoryFilters() {
        assertThatThrownBy(() -> searchProfessionals.search(null, null, null, null, -1, 20))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("page");
        assertThatThrownBy(() -> searchProfessionals.search(null, null, null, null, 0, 101))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("size");
        assertThatThrownBy(() -> searchProfessionals.search(0L, null, null, null, 0, 20))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("categoryId");
    }

    @Test
    void findsProfessionalByIdWithEnabledSchedules() {
        ProfessionalCategory category = new ProfessionalCategory(
            902L, "Diagnostico", "Estudios", true, CREATED_AT, CREATED_AT
        );
        categoryRepository.saveAndFlush(new ProfessionalCategoryJpaEntity(category));
        Professional ana = new Professional(
            902L, category.id(), "Lucia", "Perez", true, CREATED_AT, CREATED_AT
        );
        professionalRepository.saveAndFlush(new ProfessionalJpaEntity(
            ana,
            categoryRepository.getReferenceById(category.id())
        ));
        scheduleRepository.saveAndFlush(new WeeklyScheduleJpaEntity(
            new WeeklySchedule(
                902L,
                ana.id(),
                DayOfWeek.TUESDAY,
                LocalTime.of(10, 0),
                LocalTime.of(13, 0),
                20,
                true,
                CREATED_AT,
                CREATED_AT
            ),
            professionalRepository.getReferenceById(ana.id())
        ));

        var result = searchProfessionals.findById(ana.id());

        assertThat(result).isPresent();
        assertThat(result.orElseThrow().categoryName()).isEqualTo("Diagnostico");
        assertThat(result.orElseThrow().schedules()).singleElement()
            .extracting(schedule -> schedule.dayOfWeek())
            .isEqualTo(DayOfWeek.TUESDAY);
    }
}
