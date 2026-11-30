package um.edu.ar.catalogo_programacion2.application.catalog;

public interface ProfessionalSearchPort {

    ProfessionalSearchPage search(ProfessionalSearchCriteria criteria, int page, int size);
}
