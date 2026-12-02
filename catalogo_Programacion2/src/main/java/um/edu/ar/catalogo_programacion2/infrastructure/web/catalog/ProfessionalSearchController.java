package um.edu.ar.catalogo_programacion2.infrastructure.web.catalog;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import um.edu.ar.catalogo_programacion2.application.catalog.ProfessionalSearchItem;
import um.edu.ar.catalogo_programacion2.application.catalog.SearchProfessionalsUseCase;

import java.time.LocalDate;

@RestController
@RequestMapping("/api/professionals")
public class ProfessionalSearchController {

    private final SearchProfessionalsUseCase searchProfessionals;

    public ProfessionalSearchController(SearchProfessionalsUseCase searchProfessionals) {
        this.searchProfessionals = searchProfessionals;
    }

    @GetMapping("/{professionalId}")
    public ProfessionalResponse getById(
        @PathVariable Long professionalId
    ) {
        ProfessionalSearchItem item = searchProfessionals.findById(professionalId)
            .orElseThrow(() -> new org.springframework.web.server.ResponseStatusException(
                org.springframework.http.HttpStatus.NOT_FOUND,
                "Professional not found."
            ));
        return ProfessionalResponse.from(item);
    }

    @GetMapping
    public ProfessionalSearchResponse search(
        @RequestParam(required = false) Long categoryId,
        @RequestParam(required = false) String name,
        @RequestParam(required = false) Boolean enabled,
        @RequestParam(required = false) LocalDate availableOn,
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "20") int size
    ) {
        try {
            return ProfessionalSearchResponse.from(
                searchProfessionals.search(categoryId, name, enabled, availableOn, page, size)
            );
        } catch (IllegalArgumentException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, exception.getMessage(), exception);
        }
    }
}
