package um.edu.ar.catalogo_programacion2.infrastructure.web.catalog;

import um.edu.ar.catalogo_programacion2.application.catalog.ProfessionalSearchItem;
import um.edu.ar.catalogo_programacion2.domain.catalog.model.WeeklySchedule;

import java.util.List;

public record ProfessionalResponse(
    Long id,
    Long categoryId,
    String categoryName,
    String firstName,
    String lastName,
    boolean enabled,
    List<WeeklySchedule> schedules
) {
    public ProfessionalResponse {
        schedules = List.copyOf(schedules);
    }

    static ProfessionalResponse from(ProfessionalSearchItem item) {
        return new ProfessionalResponse(
            item.id(),
            item.categoryId(),
            item.categoryName(),
            item.firstName(),
            item.lastName(),
            item.enabled(),
            item.schedules()
        );
    }
}
