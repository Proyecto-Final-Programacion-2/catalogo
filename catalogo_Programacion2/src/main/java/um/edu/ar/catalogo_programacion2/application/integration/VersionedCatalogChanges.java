package um.edu.ar.catalogo_programacion2.application.integration;

public record VersionedCatalogChanges(long version, CatalogChanges changes, ChangedCatalogEntities entities) {
    public VersionedCatalogChanges {
        if (version < 1 || changes == null || entities == null || changes.version() != version) {
            throw new IllegalArgumentException("Versioned catalog changes are inconsistent.");
        }
    }
}
