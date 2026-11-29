package um.edu.ar.catalogo_programacion2.application.integration;

import java.time.LocalDate;
import java.util.List;

public record CatedraOccupancies(
    long professionalId,
    LocalDate from,
    LocalDate to,
    List<CatedraOccupancy> occupancies
) {
    public CatedraOccupancies {
        occupancies = List.copyOf(occupancies);
    }
}
