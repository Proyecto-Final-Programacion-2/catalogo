package um.edu.ar.catalogo_programacion2.infrastructure.persistence.catalog;

import org.springframework.data.jpa.repository.JpaRepository;

public interface SpringDataProcessedCatalogEventRepository
    extends JpaRepository<ProcessedCatalogEventJpaEntity, String> {
}
