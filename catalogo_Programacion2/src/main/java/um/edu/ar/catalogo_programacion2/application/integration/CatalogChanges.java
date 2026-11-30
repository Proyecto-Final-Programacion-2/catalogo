package um.edu.ar.catalogo_programacion2.application.integration;

import java.util.Set;

public record CatalogChanges(
    long version,
    Set<Long> professionalCategoryIds,
    Set<Long> professionalIds,
    Set<Long> weeklyScheduleIds
) {
    public CatalogChanges {
        if (version < 1) {
            throw new IllegalArgumentException("Change version must be positive.");
        }
        professionalCategoryIds = Set.copyOf(professionalCategoryIds);
        professionalIds = Set.copyOf(professionalIds);
        weeklyScheduleIds = Set.copyOf(weeklyScheduleIds);
        if (professionalCategoryIds.stream().anyMatch(id -> id == null || id < 1)
            || professionalIds.stream().anyMatch(id -> id == null || id < 1)
            || weeklyScheduleIds.stream().anyMatch(id -> id == null || id < 1)) {
            throw new IllegalArgumentException("Changed entity IDs must be positive.");
        }
    }
}
