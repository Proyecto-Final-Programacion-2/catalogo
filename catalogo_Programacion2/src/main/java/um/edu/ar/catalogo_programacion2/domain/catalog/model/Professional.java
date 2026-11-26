package um.edu.ar.catalogo_programacion2.domain.catalog.model;

import java.time.Instant;

/**
 * Profesional asociado a una categoría mediante su identificador.
 */
public record Professional(
    Long id,
    Long categoryId,
    String firstName,
    String lastName,
    boolean enabled,
    Instant createdAt,
    Instant updatedAt
) {
    public Professional {
        // categoryId mantiene la relación sin acoplar el dominio a una entidad JPA.
        requirePositive(id, "id");
        requirePositive(categoryId, "categoryId");
        requireText(firstName, "firstName");
        requireText(lastName, "lastName");
        requireTimestamp(createdAt, "createdAt");
        requireTimestamp(updatedAt, "updatedAt");
    }

    private static void requirePositive(Long value, String field) {
        if (value == null || value < 1) {
            throw new IllegalArgumentException(field + " must be positive");
        }
    }

    private static void requireText(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(field + " is required");
        }
    }

    private static void requireTimestamp(Instant value, String field) {
        if (value == null) {
            throw new IllegalArgumentException(field + " is required");
        }
    }
}
