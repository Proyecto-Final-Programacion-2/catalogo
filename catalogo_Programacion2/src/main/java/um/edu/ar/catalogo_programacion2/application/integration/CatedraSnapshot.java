package um.edu.ar.catalogo_programacion2.application.integration;

import um.edu.ar.catalogo_programacion2.domain.catalog.model.Professional;
import um.edu.ar.catalogo_programacion2.domain.catalog.model.ProfessionalCategory;
import um.edu.ar.catalogo_programacion2.domain.catalog.model.WeeklySchedule;

import java.time.Instant;
import java.util.List;

public record CatedraSnapshot(
    long snapshotVersion,
    Instant generatedAt,
    List<ProfessionalCategory> professionalCategories,
    List<Professional> professionals,
    List<WeeklySchedule> weeklySchedules
) {
    public CatedraSnapshot {
        if (snapshotVersion < 0) {
            throw new IllegalArgumentException("snapshotVersion must not be negative");
        }
        if (generatedAt == null) {
            throw new IllegalArgumentException("generatedAt is required");
        }
        professionalCategories = List.copyOf(professionalCategories);
        professionals = List.copyOf(professionals);
        weeklySchedules = List.copyOf(weeklySchedules);
    }
}
