package um.edu.ar.catalogo_programacion2.application.integration;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;

public record CatedraOccupancy(
    LocalDate date,
    LocalTime startTime,
    Status status,
    Instant expiresAt
) {
    public enum Status {
        CONFIRMED,
        HELD
    }
}
