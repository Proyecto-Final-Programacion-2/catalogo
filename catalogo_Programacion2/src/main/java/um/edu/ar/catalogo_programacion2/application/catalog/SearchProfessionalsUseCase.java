package um.edu.ar.catalogo_programacion2.application.catalog;

import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.Locale;
import java.util.Optional;

@Service
public class SearchProfessionalsUseCase {

    private static final int MAX_PAGE_SIZE = 100;
    private static final int MAX_NAME_LENGTH = 100;

    private final ProfessionalSearchPort professionalSearchPort;

    public SearchProfessionalsUseCase(ProfessionalSearchPort professionalSearchPort) {
        this.professionalSearchPort = professionalSearchPort;
    }

    public ProfessionalSearchPage search(
        Long categoryId,
        String name,
        Boolean enabled,
        LocalDate availableOn,
        int page,
        int size
    ) {
        if (categoryId != null && categoryId < 1) {
            throw new IllegalArgumentException("categoryId must be positive.");
        }
        if (page < 0) {
            throw new IllegalArgumentException("page must not be negative.");
        }
        if (size < 1 || size > MAX_PAGE_SIZE) {
            throw new IllegalArgumentException("size must be between 1 and 100.");
        }
        if (name != null && name.trim().length() > MAX_NAME_LENGTH) {
            throw new IllegalArgumentException("name must not exceed 100 characters.");
        }

        String normalizedName = name == null || name.isBlank()
            ? null
            : name.trim().toLowerCase(Locale.ROOT);
        ProfessionalSearchCriteria criteria = new ProfessionalSearchCriteria(
            categoryId,
            normalizedName,
            enabled,
            availableOn == null ? null : availableOn.getDayOfWeek()
        );
        return professionalSearchPort.search(criteria, page, size);
    }

    public Optional<ProfessionalSearchItem> findById(Long professionalId) {
        if (professionalId == null || professionalId < 1) {
            throw new IllegalArgumentException("professionalId must be positive.");
        }
        return professionalSearchPort.findById(professionalId);
    }
}
