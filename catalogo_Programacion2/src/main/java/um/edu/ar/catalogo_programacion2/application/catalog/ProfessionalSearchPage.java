package um.edu.ar.catalogo_programacion2.application.catalog;

import java.util.List;

public record ProfessionalSearchPage(
    List<ProfessionalSearchItem> content,
    int page,
    int size,
    long totalElements,
    int totalPages
) {
    public ProfessionalSearchPage {
        content = List.copyOf(content);
    }
}
