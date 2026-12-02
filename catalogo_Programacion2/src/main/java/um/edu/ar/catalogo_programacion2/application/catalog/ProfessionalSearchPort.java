package um.edu.ar.catalogo_programacion2.application.catalog;

import java.util.Optional;

public interface ProfessionalSearchPort {

    ProfessionalSearchPage search(ProfessionalSearchCriteria criteria, int page, int size);

    Optional<ProfessionalSearchItem> findById(Long professionalId);
}
