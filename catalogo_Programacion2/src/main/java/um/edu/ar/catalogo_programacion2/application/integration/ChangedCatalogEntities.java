package um.edu.ar.catalogo_programacion2.application.integration;

import um.edu.ar.catalogo_programacion2.domain.catalog.model.Professional;
import um.edu.ar.catalogo_programacion2.domain.catalog.model.ProfessionalCategory;
import um.edu.ar.catalogo_programacion2.domain.catalog.model.WeeklySchedule;

import java.util.Map;

public record ChangedCatalogEntities(
    Map<Long, ProfessionalCategory> professionalCategories,
    Map<Long, Professional> professionals,
    Map<Long, WeeklySchedule> weeklySchedules
) {
    public ChangedCatalogEntities {
        professionalCategories = Map.copyOf(professionalCategories);
        professionals = Map.copyOf(professionals);
        weeklySchedules = Map.copyOf(weeklySchedules);
    }
}
