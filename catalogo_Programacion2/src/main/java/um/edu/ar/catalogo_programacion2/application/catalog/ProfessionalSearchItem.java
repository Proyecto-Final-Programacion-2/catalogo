package um.edu.ar.catalogo_programacion2.application.catalog;

import um.edu.ar.catalogo_programacion2.domain.catalog.model.WeeklySchedule;

import java.util.List;

public record ProfessionalSearchItem(
    Long id,
    Long categoryId,
    String categoryName,
    String firstName,
    String lastName,
    boolean enabled,
    List<WeeklySchedule> schedules
) {
    public ProfessionalSearchItem {
        schedules = List.copyOf(schedules);
    }
}
