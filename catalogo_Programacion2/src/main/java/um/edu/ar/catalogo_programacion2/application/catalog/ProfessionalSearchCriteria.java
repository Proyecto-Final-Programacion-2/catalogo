package um.edu.ar.catalogo_programacion2.application.catalog;

import java.time.DayOfWeek;

public record ProfessionalSearchCriteria(
    Long categoryId,
    String name,
    Boolean enabled,
    DayOfWeek availableOnDay
) {
}
