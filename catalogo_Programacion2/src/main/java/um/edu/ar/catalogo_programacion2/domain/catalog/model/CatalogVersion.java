package um.edu.ar.catalogo_programacion2.domain.catalog.model;

import java.time.Instant;
import java.util.Objects;

/**
 * Versión de la copia local; recordar avanzar cuando una sincronización completa sea aplicada.
 */
public record CatalogVersion(long version, Instant updatedAt) {
    public CatalogVersion {
        if (version < 0) {
            throw new IllegalArgumentException("version must not be negative");
        }
        Objects.requireNonNull(updatedAt, "updatedAt is required");
    }
}
