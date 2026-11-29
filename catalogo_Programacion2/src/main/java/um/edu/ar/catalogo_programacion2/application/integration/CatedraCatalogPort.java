package um.edu.ar.catalogo_programacion2.application.integration;

import java.time.LocalDate;

public interface CatedraCatalogPort {

    CatedraSnapshot fetchSnapshot();

    CatedraOccupancies fetchOccupancies(long professionalId, LocalDate from, LocalDate to);
}
