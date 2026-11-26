package um.edu.ar.catalogo_programacion2.domain.catalog.model;

import java.time.Instant;

/**
 * Modelo de dominio de una categoría; no depende de JPA ni de Spring.
 */
public record ProfessionalCategory(
    Long id,
    String name,
    String description,
    boolean enabled,
    Instant createdAt,
    Instant updatedAt
) {
    public ProfessionalCategory {
        // Los datos inválidos se rechazan antes de llegar al adaptador de persistencia.
        requirePositive(id, "id");
        requireText(name, "name");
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
