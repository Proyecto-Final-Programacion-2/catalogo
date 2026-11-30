package um.edu.ar.catalogo_programacion2.infrastructure.web.catalog;

import um.edu.ar.catalogo_programacion2.application.catalog.ProfessionalSearchPage;

import java.util.List;

public record ProfessionalSearchResponse(
    List<ProfessionalResponse> content,
    int page,
    int size,
    long totalElements,
    int totalPages
) {
    public ProfessionalSearchResponse {
        content = List.copyOf(content);
    }

    static ProfessionalSearchResponse from(ProfessionalSearchPage page) {
        return new ProfessionalSearchResponse(
            page.content().stream().map(ProfessionalResponse::from).toList(),
            page.page(),
            page.size(),
            page.totalElements(),
            page.totalPages()
        );
    }
}
