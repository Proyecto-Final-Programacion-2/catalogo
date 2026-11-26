package um.edu.ar.catalogo_programacion2.domain.catalog.model;

import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalTime;
import java.util.Objects;

/**
 * Franja semanal de atención de un profesional.
 */
public record WeeklySchedule(
    Long id,
    Long professionalId,
    DayOfWeek dayOfWeek,
    LocalTime startTime,
    LocalTime endTime,
    int slotDurationMinutes,
    boolean enabled,
    Instant createdAt,
    Instant updatedAt
) {
    public WeeklySchedule {
        requirePositive(id, "id");
        requirePositive(professionalId, "professionalId");
        Objects.requireNonNull(dayOfWeek, "dayOfWeek is required");
        Objects.requireNonNull(startTime, "startTime is required");
        Objects.requireNonNull(endTime, "endTime is required");
        // Una agenda de duración cero o invertida no puede generar turnos válidos.
        if (!endTime.isAfter(startTime)) {
            throw new IllegalArgumentException("endTime must be after startTime");
        }
        if (slotDurationMinutes < 1) {
            throw new IllegalArgumentException("slotDurationMinutes must be positive");
        }
        Objects.requireNonNull(createdAt, "createdAt is required");
        Objects.requireNonNull(updatedAt, "updatedAt is required");
    }

    private static void requirePositive(Long value, String field) {
        if (value == null || value < 1) {
            throw new IllegalArgumentException(field + " must be positive");
        }
    }
}
