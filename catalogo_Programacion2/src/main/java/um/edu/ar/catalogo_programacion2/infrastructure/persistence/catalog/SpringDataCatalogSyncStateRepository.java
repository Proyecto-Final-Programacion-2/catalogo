package um.edu.ar.catalogo_programacion2.infrastructure.persistence.catalog;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface SpringDataCatalogSyncStateRepository extends JpaRepository<CatalogSyncStateJpaEntity, Integer> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select state from CatalogSyncStateJpaEntity state where state.id = :id")
    java.util.Optional<CatalogSyncStateJpaEntity> findByIdForUpdate(@Param("id") Integer id);
}
