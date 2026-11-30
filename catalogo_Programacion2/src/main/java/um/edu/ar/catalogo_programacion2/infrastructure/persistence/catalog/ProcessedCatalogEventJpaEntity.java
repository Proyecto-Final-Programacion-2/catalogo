package um.edu.ar.catalogo_programacion2.infrastructure.persistence.catalog;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import um.edu.ar.catalogo_programacion2.application.integration.CatalogUpdatedEvent;

import java.time.Instant;

@Entity
@Table(name = "processed_catalog_event")
public class ProcessedCatalogEventJpaEntity {

    @Id
    @Column(name = "event_id", length = 200)
    private String eventId;

    @Column(name = "catalog_version", nullable = false)
    private long catalogVersion;

    @Column(name = "processed_at", nullable = false)
    private Instant processedAt;

    protected ProcessedCatalogEventJpaEntity() {
    }

    ProcessedCatalogEventJpaEntity(CatalogUpdatedEvent event) {
        this.eventId = event.eventId();
        this.catalogVersion = event.newVersion();
        this.processedAt = Instant.now();
    }
}
