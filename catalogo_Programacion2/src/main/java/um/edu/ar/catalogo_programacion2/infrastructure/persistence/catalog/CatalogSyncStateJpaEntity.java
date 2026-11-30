package um.edu.ar.catalogo_programacion2.infrastructure.persistence.catalog;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import um.edu.ar.catalogo_programacion2.domain.catalog.model.CatalogVersion;

import java.time.Instant;

/**
 * Estado persistente único de sincronización, separado de las entidades del catálogo.
 */
@Entity
@Table(name = "catalog_sync_state")
public class CatalogSyncStateJpaEntity {

    @Id
    private Integer id;

    @Column(nullable = false)
    private long version;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected CatalogSyncStateJpaEntity() {
    }

    // La migración reserva el ID 1 para garantizar una sola versión local.
    CatalogSyncStateJpaEntity(CatalogVersion catalogVersion) {
        this.id = 1;
        this.version = catalogVersion.version();
        this.updatedAt = catalogVersion.updatedAt();
    }

    CatalogVersion toDomain() {
        return new CatalogVersion(version, updatedAt);
    }

    void update(CatalogVersion catalogVersion) {
        this.version = catalogVersion.version();
        this.updatedAt = catalogVersion.updatedAt();
    }
}
